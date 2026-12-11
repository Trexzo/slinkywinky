// Independent standalone host-session runner. Only local profiles and
// offline source snapshots are accepted; no game APIs or injected actions.
#include "slinkywinky/session.hpp"
#include <array>
#include <charconv>
#include <cctype>
#include <limits>
#include <optional>
#include <cmath>
#include <cstdint>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <locale>
#include <sstream>
#include <stdexcept>
#include <string>
#include <string_view>
#include <system_error>
#include <vector>

using namespace slinkywinky;
namespace {
ClientSettings profile_for(const char* path) {
    if(path) {
        const auto loaded=load_settings(std::filesystem::path(path));
        if(!loaded.valid)
            throw std::runtime_error("invalid standalone profile: "+loaded.error);
        return loaded.settings;
    }
    ClientSettings settings;
    settings.combat.auto_clicker_enabled=true;
    settings.combat.aim_enabled=true;
    return settings;
}
// Preserve the legacy 30-row CSV contract, but execute through the admitted
// HostSession profile and its real RuntimeMailbox, not a bypassing coordinator.
int demo(const ClientSettings& settings) {
    HostSession host({1,2,3,4});
    if(!host.attach() || !host.configure(settings,false,false) ||
       !host.start_world())return 3;
    TickSnapshot s;
    s.world_valid=true;s.generation=host.mailbox().generation();
    s.holding_weapon=true;s.mouse_left=true;
    s.target=Target{5,{2,0,0},true,true};
    std::cout<<"time_ms,attack,left_edge,right_edge,yaw,pitch\n";
    for(std::uint64_t i=0;i<30;++i) {
        s.elapsed_ms=100+i*20;
        const auto batch=host.tick(s);
        if(!batch.valid || batch.emergency_release)return 4;
        const auto& d=batch.decision;
        std::cout<<s.elapsed_ms<<','<<d.attempt_attack<<','
                 <<static_cast<int>(d.left_edge)<<','
                 <<static_cast<int>(d.right_edge)<<',';
        if(d.rotation)std::cout<<d.rotation->yaw<<','<<d.rotation->pitch;
        else std::cout<<"none,none";
        std::cout<<'\n';
    }
    return host.shutdown(false,false).valid?0:4;
}
std::uint64_t integer(std::string_view s) {
    std::uint64_t n=0;
    const auto parsed=std::from_chars(s.data(),s.data()+s.size(),n);
    if(s.empty() || parsed.ec!=std::errc{} || parsed.ptr!=s.data()+s.size())
        throw std::runtime_error("invalid integer");
    return n;
}
bool flag(std::string_view s) {
    if(s=="0")return false;
    if(s=="1")return true;
    throw std::runtime_error("invalid binary flag");
}
double finite_number(std::string_view s,double minimum,double maximum) {
    std::istringstream input{std::string(s)};
    input.imbue(std::locale::classic());
    double n=0;
    if(s.empty() || !(input>>n) || !std::isfinite(n) ||
       n<minimum || n>maximum)throw std::runtime_error("invalid float");
    input>>std::ws;
    if(!input.eof())throw std::runtime_error("trailing numeric characters");
    return n;
}
std::vector<std::string_view> fields(const std::string& line) {
    std::vector<std::string_view> out;
    std::size_t start=0;
    for(std::size_t i=0;i<=line.size();++i)
        if(i==line.size() || line[i]==',') {
            out.emplace_back(line.data()+start,i-start);
            start=i+1;
        }
    return out;
}
TickSnapshot parse_tick(const std::vector<std::string_view>& f,
                        std::uint64_t generation) {
    // tick,time_ms,world_valid,gui_open,mouse_left,mouse_right,
    // holding_weapon,sprinting,hurt_time,last_attacker_time,yaw,pitch,
    // target_distance,target_visible,target_alive
    if(f.size()!=15 || f[0]!="tick")
        throw std::runtime_error("tick requires exactly fourteen values");
    TickSnapshot s;
    s.generation=generation;s.elapsed_ms=integer(f[1]);
    s.world_valid=flag(f[2]);s.gui_open=flag(f[3]);
    s.mouse_left=flag(f[4]);s.mouse_right=flag(f[5]);
    s.holding_weapon=flag(f[6]);s.sprinting=flag(f[7]);
    const auto hurt=integer(f[8]),attacker=integer(f[9]);
    if(hurt>10 || attacker>10000)
        throw std::runtime_error("invalid combat status");
    s.hurt_time=static_cast<int>(hurt);
    s.last_attacker_time=static_cast<int>(attacker);
    s.yaw=static_cast<float>(finite_number(f[10],-180,180));
    s.pitch=static_cast<float>(finite_number(f[11],-90,90));
    const auto distance=finite_number(f[12],0,10000);
    const bool visible=flag(f[13]),alive=flag(f[14]);
    if(distance>0)s.target=Target{5,{distance,0,0},visible,alive};
    else if(visible || alive)
        throw std::runtime_error("target flags without target distance");
    return s;
}
// A profile change in an offline trace refers only to a neighbouring
// filename. Reject absolute paths, traversal, control characters and OS
// separators: these replay inputs should never read unrelated local files.
bool profile_filename(std::string_view item) noexcept {
    if(item.empty() || item.size()>96 || item.front()=='.')
        return false;
    for(const unsigned char c:item)
        if(!((c>='a'&&c<='z') || (c>='A'&&c<='Z') ||
             (c>='0'&&c<='9') || c=='_' || c=='-' || c=='.'))
            return false;
    return item.find("..")==std::string_view::npos;
}
std::size_t releases(const HostBatch& batch) {
    std::size_t count=0;
    for(const auto& command:batch.commands)
        if(command.kind==CommandKind::release_all)++count;
    return count;
}
void print(std::string_view name,std::uint64_t time,
           std::uint64_t generation,const HostBatch& batch) {
    std::cout<<name<<','<<time<<','<<generation<<','
             <<batch.valid<<','<<batch.emergency_release<<','
             <<batch.decision.attempt_attack<<','
             <<batch.commands.size()<<','<<releases(batch)<<','
             <<batch.released_packet_notices.size()<<'\n';
}
int replay(const std::filesystem::path& path,const ClientSettings& settings) {
    std::ifstream input(path);
    if(!input)throw std::runtime_error("cannot open offline trace");
    HostSession host({1,2,3,4});
    if(!host.attach() || !host.configure(settings,false,false))
        throw std::runtime_error("cannot configure offline host");
    std::cout<<"event,time_ms,generation,valid,emergency,attack,commands,releases,packet_releases\n";
    std::size_t line_no=0,ticks=0,starts=0,release_count=0,attacks=0,refused=0;
    std::size_t packet_queued=0,packet_released=0,profile_requests=0,profile_restarts=0;
    // Keep the exact release command produced by this SAME existing
    // HostSession. The explicit offline "ack-release" record means the
    // synthetic host has accepted/applied that release, not a game action.
    std::optional<Command> pending_release;
    const auto retain_release=[&](const HostBatch& batch) {
        if(batch.commands.size()==1u &&
           batch.commands.front().kind==CommandKind::release_all)
            pending_release=batch.commands.front();
    };
    bool closed=false;
    // The limit is enforced by istream BEFORE allocating an arbitrary-length
    // std::string. 513 chars cover 512 bytes plus optional CR on Windows.
    std::array<char,514> buffer{};
    while(input.getline(buffer.data(),static_cast<std::streamsize>(buffer.size()))) {
        ++line_no;
        if(line_no>10000)
            throw std::runtime_error("trace exceeds 10000 lines");
        std::string line(buffer.data());
        if(!line.empty() && line.back()=='\r')line.pop_back();
        if(line.size()>512)
            throw std::runtime_error("trace line exceeds 512 bytes");
        if(line.empty() || line[0]=='#')continue;
        if(closed)
            throw std::runtime_error("trace continues after shutdown");
        try {
            const auto f=fields(line);
            if(f.size()==1 && f[0]=="start") {
                if(!host.start_world())
                    throw std::runtime_error("start requires attached host");
                ++starts;
                HostBatch accepted;accepted.valid=true;
                print("start",0,host.mailbox().generation(),accepted);
            } else if(f.size()==1 && f[0]=="leave") {
                const auto gen=host.mailbox().generation();
                const auto batch=host.leave_world(false,false);
                if(!batch.valid)throw std::runtime_error("leave without world");
                release_count+=releases(batch);
                retain_release(batch);
                print("leave",0,gen,batch);
            } else if(f.size()==1 && f[0]=="ack-release") {
                if(!pending_release ||
                   !host.acknowledge_release_applied(*pending_release))
                    throw std::runtime_error(
                        "release acknowledgement requires pending owner receipt");
                const auto released_generation=pending_release->generation;
                pending_release.reset();
                HostBatch accepted;accepted.valid=true;
                print("ack-release",0,released_generation,accepted);
            } else if(f.size()==2 && f[0]=="profile") {
                if(!profile_filename(f[1]))
                    throw std::runtime_error("unsafe profile filename");
                const auto loaded=load_settings(
                    path.parent_path()/std::string(f[1]));
                if(!loaded.valid)
                    throw std::runtime_error("invalid trace profile: "+loaded.error);
                const auto gen=host.mailbox().generation();
                const auto configured=host.configure(
                    loaded.settings,false,false);
                if(!configured || !configured->valid)
                    throw std::runtime_error("profile admission refused");
                ++profile_requests;
                release_count+=releases(*configured);
                retain_release(*configured);
                if(configured->emergency_release)++profile_restarts;
                print("profile",0,gen,*configured);
            } else if(f.size()==3 && f[0]=="packet") {
                const auto id=integer(f[1]),timestamp=integer(f[2]);
                if(id==0 || id>std::numeric_limits<std::uint32_t>::max() ||
                   !host.queue_packet_notice(
                       static_cast<std::uint32_t>(id),timestamp))
                    throw std::runtime_error("packet identity admission refused");
                ++packet_queued;
                HostBatch admitted;admitted.valid=true;
                print("packet",timestamp,host.mailbox().generation(),admitted);
            } else if(f.size()==1 && f[0]=="shutdown") {
                const auto gen=host.mailbox().generation();
                const auto batch=host.shutdown(false,false);
                if(!batch.valid)throw std::runtime_error("shutdown refused");
                release_count+=releases(batch);
                print("shutdown",0,gen,batch);
                closed=true;
            } else if(!f.empty() && f[0]=="tick") {
                const auto gen=host.mailbox().generation();
                const auto snapshot=parse_tick(f,gen);
                const auto batch=host.tick(snapshot);
                ++ticks;
                if(!batch.valid)++refused;
                if(batch.decision.attempt_attack)++attacks;
                release_count+=releases(batch);
                packet_released+=batch.released_packet_notices.size();
                retain_release(batch);
                print("tick",snapshot.elapsed_ms,gen,batch);
            } else throw std::runtime_error("unknown trace record");
        } catch(const std::exception& e) {
            throw std::runtime_error("trace line "+std::to_string(line_no)+
                                     ": "+e.what());
        }
    }
    if(input.bad() || (input.fail() && !input.eof()))
        throw std::runtime_error("trace contains an oversized or unreadable line");
    if(!closed || starts==0 || ticks==0)
        throw std::runtime_error("incomplete trace: start, tick and shutdown required");
    std::cout<<"TRACE_REPLAY_PASS ticks="<<ticks<<" starts="<<starts
             <<" releases="<<release_count<<" attacks="<<attacks
             <<" refused="<<refused
             <<" profiles="<<profile_requests
             <<" profile_restarts="<<profile_restarts
             <<" packets_queued="<<packet_queued
             <<" packets_released="<<packet_released<<'\n';
    return 0;
}
void usage() {
    std::cerr<<"Usage: slinkywinky_offline_demo [profile.conf]\n"
                "       slinkywinky_offline_demo --trace trace.csv [profile.conf]\n"
                "Independent offline decisions only; no external game actions.\n";
}
} // namespace
int main(int argc,char** argv) {
    try {
        if(argc>=2 && std::string_view(argv[1])=="--trace") {
            if(argc<3 || argc>4){usage();return 2;}
            return replay(std::filesystem::path(argv[2]),
                          profile_for(argc==4?argv[3]:nullptr));
        }
        if(argc>2 || (argc==2 && argv[1][0]=='-')){
            usage();return 2;
        }
        return demo(profile_for(argc==2?argv[1]:nullptr));
    } catch(const std::exception& e) {
        std::cerr<<"STANDALONE_HOST_ERROR: "<<e.what()<<'\n';
        return 3;
    }
}
