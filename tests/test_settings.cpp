#include "slinkywinky/settings.hpp"
#include <cmath>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <iterator>
#include <locale>
#include <random>
#include <stdexcept>
#include <thread>
#include <utility>
using namespace slinkywinky;
#define CHECK(c) do { if(!(c)) throw std::runtime_error("FAIL line "+std::to_string(__LINE__)+": " #c); } while(false)
namespace {
struct CommaDecimal : std::numpunct<char> {
    char do_decimal_point() const override {return ',';}
    char do_thousands_sep() const override {return '.';}
    std::string do_grouping() const override {return "\3";}
};
struct RestoreLocale {
    std::locale old=std::locale();
    ~RestoreLocale(){std::locale::global(old);}
};
struct Scratch {
    std::filesystem::path path;
    Scratch() {
        std::random_device random;
        for(unsigned i=0;i<32;++i) {
            auto candidate=std::filesystem::temp_directory_path()/
                ("slinkywinky-settings-"+std::to_string(random()));
            if(std::filesystem::create_directory(candidate)) {
                path=std::move(candidate);return;
            }
        }
        throw std::runtime_error("could not create isolated test directory");
    }
    ~Scratch(){std::error_code e;std::filesystem::remove_all(path,e);}
};
std::string bytes(const std::filesystem::path& path) {
    std::ifstream input(path,std::ios::binary);
    return std::string(std::istreambuf_iterator<char>(input),{});
}
void write(const std::filesystem::path& path,const std::string& value) {
    std::ofstream out(path,std::ios::binary|std::ios::trunc);
    out.write(value.data(),static_cast<std::streamsize>(value.size()));
    CHECK(static_cast<bool>(out));
}
}
int main() {
    ClientSettings cfg; cfg.combat.aim_enabled=true;cfg.combat.clicks_per_second=12.75f;
    cfg.velocity.enabled=true;cfg.backtrack_ms=250;
    const auto serial=serialize_settings(cfg);
    auto parsed=parse_settings(serial);
    CHECK(parsed.valid);
    CHECK(parsed.settings.combat.aim_enabled);
    CHECK(parsed.settings.combat.clicks_per_second==12.75f);
    CHECK(parsed.settings.backtrack_ms==250);
    CHECK(parsed.settings.velocity.enabled);
    // Maintained three-module movement settings remain disabled by default,
    // support versioned saves, and reject malformed offline source controls.
    CHECK(!parsed.settings.strafe_enabled &&
          !parsed.settings.fast_accel_enabled &&
          !parsed.settings.safe_walk_enabled);
    auto movement=cfg;
    movement.strafe_enabled=movement.fast_accel_enabled=
        movement.safe_walk_enabled=true;
    movement.strafe.strength_ground=0.75;
    movement.fast_accel.acceleration=0.65f;
    movement.safe_walk.motion_multiplier=0.85f;
    auto movementParsed=parse_settings(serialize_settings(movement));
    CHECK(movementParsed.valid &&
          movementParsed.settings.strafe_enabled &&
          movementParsed.settings.fast_accel_enabled &&
          movementParsed.settings.safe_walk_enabled);
    CHECK(movementParsed.settings.strafe.strength_ground==0.75);
    CHECK(movementParsed.settings.fast_accel.acceleration==0.65f);
    CHECK(movementParsed.settings.safe_walk.motion_multiplier==0.85f);
    CHECK(!parse_settings("version=1\nfast_accel_strength=1.2\n").valid);
    CHECK(!parse_settings("version=1\nstrafe_ground=NaN\n").valid);
    CHECK(!parse_settings("version=1\nsafe_walk_multiplier=-1\n").valid);
    CHECK(!parse_settings("version=1\nstrafe_enabled=true\nstrafe_enabled=false\n").valid);
    // Independent input and Keep Sprint profile controls are inert by
    // default. Reject non-finite/out-of-range profile motion factors.
    CHECK(!movementParsed.settings.null_move_enabled &&
          !movementParsed.settings.instant_stop_enabled &&
          !movementParsed.settings.keep_sprint_enabled);
    auto inputPolicies=movementParsed.settings;
    inputPolicies.null_move_enabled=true;
    inputPolicies.instant_stop_enabled=true;
    inputPolicies.keep_sprint_enabled=true;
    inputPolicies.keep_sprint_multiplier=0.95f;
    inputPolicies.keep_sprint_require_ground=true;
    auto verifiedInput=parse_settings(serialize_settings(inputPolicies));
    CHECK(verifiedInput.valid &&
          verifiedInput.settings.null_move_enabled &&
          verifiedInput.settings.instant_stop_enabled &&
          verifiedInput.settings.keep_sprint_enabled &&
          verifiedInput.settings.keep_sprint_require_ground &&
          verifiedInput.settings.keep_sprint_multiplier==0.95f);
    CHECK(!parse_settings("version=1\nkeep_sprint_multiplier=NaN\n").valid);
    CHECK(!parse_settings("version=1\nkeep_sprint_multiplier=3\n").valid);
    CHECK(!parse_settings("version=1\nnull_move_enabled=true\nnull_move_enabled=false\n").valid);
    // Source interaction policies remain disabled by default; their
    // profile values are versioned, bounded, and roundtrip atomically.
    CHECK(!movementParsed.settings.no_slow_enabled &&
          !movementParsed.settings.no_hit_delay_enabled &&
          !movementParsed.settings.item_use_fix_enabled &&
          !movementParsed.settings.no_use_delay_enabled);
    auto usePolicies=movementParsed.settings;
    usePolicies.no_slow_enabled=true;
    usePolicies.no_slow.bow_multiplier=0.8f;
    usePolicies.no_hit_delay_enabled=true;
    usePolicies.no_hit_delay_mode=1;
    usePolicies.item_use_fix_enabled=true;
    usePolicies.no_use_delay_enabled=true;
    usePolicies.no_use_delay_allow_desync=true;
    const auto verifiedUse=parse_settings(serialize_settings(usePolicies));
    CHECK(verifiedUse.valid &&
          verifiedUse.settings.no_slow_enabled &&
          verifiedUse.settings.no_slow.bow_multiplier==0.8f &&
          verifiedUse.settings.no_hit_delay_enabled &&
          verifiedUse.settings.no_hit_delay_mode==1 &&
          verifiedUse.settings.item_use_fix_enabled &&
          verifiedUse.settings.no_use_delay_enabled &&
          verifiedUse.settings.no_use_delay_allow_desync);
    CHECK(!parse_settings("version=1\nno_slow_bow_multiplier=nan\n").valid);
    CHECK(!parse_settings("version=1\nno_slow_consumable_multiplier=3\n").valid);
    CHECK(!parse_settings("version=1\nno_hit_delay_mode=2\n").valid);
    CHECK(!parse_settings("version=1\nno_use_delay_enabled=true\nno_use_delay_enabled=false\n").valid);
    // Independent event-2/3 packet proposals are default-off, typed,
    // preserved in v1 profiles, and strictly mode-bounded.
    CHECK(!verifiedUse.settings.no_item_release_enabled &&
          !verifiedUse.settings.ping_fix_enabled &&
          verifiedUse.settings.no_item_release_mode==0);
    auto packetProfile=verifiedUse.settings;
    packetProfile.no_item_release_enabled=true;
    packetProfile.no_item_release_mode=2;
    packetProfile.ping_fix_enabled=true;
    const auto packetParsed=parse_settings(serialize_settings(packetProfile));
    CHECK(packetParsed.valid &&
          packetParsed.settings.no_item_release_enabled &&
          packetParsed.settings.no_item_release_mode==2 &&
          packetParsed.settings.ping_fix_enabled);
    CHECK(!parse_settings("version=1\nno_item_release_mode=3\n").valid);
    CHECK(!parse_settings("version=1\nno_item_release_mode=-1\n").valid);
    CHECK(!parse_settings("version=1\nno_item_release_enabled=1\n").valid);
    CHECK(!parse_settings("version=1\nping_fix_enabled=true\nping_fix_enabled=false\n").valid);
    CHECK(!parse_settings("version=2\n").valid);
    ClientSettings future_schema=cfg;
    future_schema.version=2;
    CHECK(serialize_settings(future_schema).find("version=2\n")!=
          std::string::npos);
    CHECK(!parse_settings(serialize_settings(future_schema)).valid);
    CHECK(!parse_settings("version=1\nclicks_per_second=NaN\n").valid);
    CHECK(!parse_settings("version=1\nclicks_per_second=0\n").valid);
    CHECK(!parse_settings("version=1\naim_enabled=true\naim_enabled=false\n").valid);
    CHECK(!parse_settings("aim_enabled=true\n").valid);
    CHECK(parse_settings("version=1\nfuture_setting=abc\n").valid);
    CHECK(!parse_settings(std::string("version=1\n#")+std::string(65536,'x')).valid);
    CHECK(!parse_settings(std::string("version=1\n#")+std::string(1,'\0')).valid);
    {
        RestoreLocale restore;
        std::locale::global(std::locale(std::locale::classic(),new CommaDecimal));
        CHECK(serialize_settings(cfg)==serial);
        CHECK(parse_settings(serial).valid);
        CHECK(!parse_settings("version=1\nclicks_per_second=12,75\n").valid);
    }
    Scratch scratch;
    const auto dir=scratch.path;
    const auto path=dir/std::filesystem::u8path(u8"profile-\u00e5.ini");
    std::string err;
    CHECK(!save_settings(path,future_schema,&err));
    CHECK(!std::filesystem::exists(path));
    CHECK(save_settings(path,cfg,&err));
    auto loaded=load_settings(path);
    CHECK(loaded.valid && loaded.settings.combat.aim_enabled);
    cfg.combat.aim_enabled=false;
    CHECK(save_settings(path,cfg,&err));
    CHECK(!load_settings(path).settings.combat.aim_enabled);
    auto backup=path;backup += ".bak";
    CHECK(bytes(backup)==serial);
    CHECK(err.empty());
    // Link creation can be unavailable on Windows without developer mode.
    // Where supported, never load or publish through a linked document.
    const auto link=dir/"profile-link.ini";
    std::error_code linkError;
    std::filesystem::create_symlink(path,link,linkError);
    if(!linkError) {
        const auto original=bytes(path);
        const auto savedBackup=bytes(backup);
        CHECK(!load_settings(link).valid);
        CHECK(!save_settings(link,cfg,&err));
        CHECK(bytes(path)==original && bytes(backup)==savedBackup);
    }
    const auto current=bytes(path);
    auto temp=path;temp += ".tmp";
    write(temp,"unrelated preexisting temporary");
    CHECK(save_settings(path,cfg,&err));
    CHECK(bytes(temp)=="unrelated preexisting temporary");
    CHECK(bytes(path)==current);
    // Failed backup publication must preserve the primary.
    std::filesystem::remove(backup);
    std::filesystem::create_directory(backup);
    CHECK(!save_settings(path,cfg,&err) && !err.empty());
    CHECK(bytes(path)==current);
    std::filesystem::remove(backup);
    // Serialize competing writers in this library instance. Both writes
    // succeed; the backup contains the other complete committed document.
    ClientSettings other=cfg;
    other.backtrack_ms=300;
    const auto other_serial=serialize_settings(other);
    bool wrote_first=false,wrote_second=false;
    std::thread first([&]{wrote_first=save_settings(path,cfg);});
    std::thread second([&]{wrote_second=save_settings(path,other);});
    first.join();second.join();
    CHECK(wrote_first && wrote_second);
    const auto winner=bytes(path);
    const auto prior=bytes(backup);
    CHECK((winner==current && prior==other_serial) ||
          (winner==other_serial && prior==current));
    // Do not silently overwrite corrupt or oversized files or destroy
    // the previous valid backup while refusing a bad primary.
    write(path,"corrupt");
    CHECK(!save_settings(path,cfg,&err));
    CHECK(bytes(path)=="corrupt");
    CHECK(bytes(backup)==prior);
    write(path,std::string(65537,'x'));
    CHECK(!load_settings(path).valid);
    CHECK(!save_settings(path,cfg,&err));
    CHECK(bytes(path).size()==65537);
    CHECK(!save_settings({},cfg,&err));
    for(const auto& item:std::filesystem::directory_iterator(dir))
        CHECK(item.path().filename().u8string().find(".slinkywinky-prefs-")!=0);
    std::cout<<"PASS bounded locale-independent settings, atomic publication, backup and failure preservation\n";
}
