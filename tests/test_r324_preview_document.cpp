#include "slinkywinky/menu_preview_document.hpp"
#include "slinkywinky/settings.hpp"
#include "../src/prefs_file_io.hpp"
#ifndef _WIN32
#include <sys/stat.h>
#else
#ifndef NOMINMAX
#define NOMINMAX
#endif
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#endif
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include <algorithm>
#include <atomic>
#include <filesystem>
#include <functional>
#include <fstream>
#include <iostream>
#include <limits>
#include <random>
#include <stdexcept>
#include <thread>
#include <utility>
using namespace slinkywinky;
namespace fs=std::filesystem;
#define CHECK(x) do {if(!(x))throw std::runtime_error("R324 line "+std::to_string(__LINE__)+": " #x);}while(false)
namespace {
struct Scratch {
    fs::path path;
    Scratch() {
        std::random_device random;
        for(unsigned i=0;i<32;++i) {
            auto candidate=fs::temp_directory_path()/("slinkywinky-r324-"+std::to_string(random()));
            if(fs::create_directory(candidate)){path=std::move(candidate);return;}
        }
        throw std::runtime_error("test directory");
    }
    ~Scratch(){std::error_code ignored;fs::remove_all(path,ignored);}
};
#ifdef _WIN32
// Genuine separate Windows processes, not a simulator or extra persistent
// runtime owner. All handles are exclusively owned by this test process.
struct R1282Handle {
    HANDLE value=nullptr;
    explicit R1282Handle(HANDLE h=nullptr):value(h){}
    R1282Handle(const R1282Handle&)=delete;
    R1282Handle& operator=(const R1282Handle&)=delete;
    ~R1282Handle(){if(value)CloseHandle(value);}
};
struct R1282Child {
    PROCESS_INFORMATION process{};
    R1282Child(const R1282Child&)=delete;
    R1282Child& operator=(const R1282Child&)=delete;
    R1282Child()=default;
    bool start(const std::wstring& command,const wchar_t* exe){
        std::wstring writable=command;
        STARTUPINFOW info{};info.cb=sizeof(info);
        if(!CreateProcessW(exe,writable.data(),nullptr,nullptr,FALSE,
                           CREATE_NO_WINDOW,nullptr,nullptr,&info,&process))
            return false;
        CloseHandle(process.hThread);
        process.hThread=nullptr;
        return true;
    }
    bool success(){
        if(!process.hProcess ||
           WaitForSingleObject(process.hProcess,20000u)!=WAIT_OBJECT_0)
            return false;
        DWORD code=999u;
        return GetExitCodeProcess(process.hProcess,&code) && code==0u;
    }
    ~R1282Child(){
        if(process.hProcess){
            DWORD code=0u;
            if(GetExitCodeProcess(process.hProcess,&code) &&
               code==STILL_ACTIVE)
                TerminateProcess(process.hProcess,99u);
            CloseHandle(process.hProcess);
        }
    }
};
std::wstring r1282_quoted(const std::wstring& value){
    return L"\"" + value + L"\"";
}
bool r1282_process_pair(const std::string& action,
                        const fs::path& sourceA,const fs::path& sourceB,
                        const fs::path& destination,
                        const fs::path& backupA,const fs::path& backupB){
    wchar_t exe[32768]{};
    const DWORD n=GetModuleFileNameW(nullptr,exe,32768u);
    if(!n || n>=32768u)return false;
    static std::atomic<unsigned> counter{0u};
    const std::wstring base=L"Local\\SlinkyWinky-R1282-"+ 
        std::to_wstring(GetCurrentProcessId())+L"-"+
        std::to_wstring(GetTickCount64())+L"-"+
        std::to_wstring(counter.fetch_add(1u));
    const std::wstring readyName=base+L"-ready";
    const std::wstring startName=base+L"-start";
    R1282Handle ready(CreateSemaphoreW(nullptr,0,2,readyName.c_str()));
    R1282Handle start(CreateEventW(nullptr,TRUE,FALSE,startName.c_str()));
    if(!ready.value || !start.value)return false;
    const std::wstring wideAction(action.begin(),action.end());
    auto cmd=[&](const fs::path& source,const fs::path& backup){
        return r1282_quoted(exe)+L" "+wideAction+L" "+
            r1282_quoted(source.wstring())+L" "+
            r1282_quoted(destination.wstring())+L" "+
            r1282_quoted(backup.wstring())+L" "+
            r1282_quoted(readyName)+L" "+
            r1282_quoted(startName);
    };
    R1282Child a,b;
    if(!a.start(cmd(sourceA,backupA),exe) ||
       !b.start(cmd(sourceB,backupB),exe))return false;
    if(WaitForSingleObject(ready.value,20000u)!=WAIT_OBJECT_0 ||
       WaitForSingleObject(ready.value,20000u)!=WAIT_OBJECT_0 ||
       !SetEvent(start.value))return false;
    // Each child loaded an independent source and reached the barrier
    // before either was allowed to enter the publication transaction.
    return a.success() && b.success();
}
int r1282_child(int argc,char** argv){
    if(argc!=7)return 2;
    const std::string mode(argv[1]);
    if(mode!="--r1282-child-preview" && mode!="--r1282-child-profile")
        return 2;
    const fs::path source(argv[2]),destination(argv[3]),backup(argv[4]);
    const std::string readyArg(argv[5]),startArg(argv[6]);
    const std::wstring readyName(readyArg.begin(),readyArg.end());
    const std::wstring startName(startArg.begin(),startArg.end());
    // Resolve the source before signaling readiness so the two processes
    // truly compete for a single destination publication, not for load.
    const auto doc=mode=="--r1282-child-preview"
        ? load_menu_preview_document(source)
        : std::optional<MenuPreviewDocument>{};
    const auto profile=mode=="--r1282-child-profile"
        ? load_settings(source) : SettingsResult{};
    if(mode=="--r1282-child-preview" ? !doc : !profile.valid)return 3;
    R1282Handle ready(OpenSemaphoreW(SEMAPHORE_MODIFY_STATE,FALSE,
                                     readyName.c_str()));
    R1282Handle start(OpenEventW(SYNCHRONIZE,FALSE,startName.c_str()));
    if(!ready.value || !start.value ||
       !ReleaseSemaphore(ready.value,1,nullptr))return 4;
    if(WaitForSingleObject(start.value,20000u)!=WAIT_OBJECT_0)return 5;
    if(doc)
        return replace_menu_preview_document_with_backup(
            destination,backup,*doc)==PreviewReplacementResult::replaced?0:6;
    return save_settings(destination,profile.settings)?0:7;
}
#endif
MenuPreviewDocument full_fixture() {
    MenuPreviewDocument d;
    d.compact=d.wide=true;d.accent_rgb=0x123456;d.scale=1.25f;
    d.aim_mode=3;d.target_mode=1;d.piercing.sort=1;d.piercing.enabled[0]=true;
    d.profiles.push_back({"Preview","Local test card","F6"});
    d.profiles.push_back({"Second","",""});
    const auto& all=recovered_widget_catalog();
    for(std::size_t i=0;i<all.size();++i) {
        const auto& w=all[i];
        const std::string_view module=w.module,group=w.group,label=w.label;
        if(module=="Piercing" || w.kind==RecoveredWidgetKind::Button ||
           (module=="Aim Assist" && w.kind==RecoveredWidgetKind::Dropdown &&
             label=="Mode" && (group=="Aim" || group=="Target")))continue;
        switch(w.kind) {
        case RecoveredWidgetKind::Boolean:d.values.push_back({i,false});break;
        case RecoveredWidgetKind::Slider:d.values.push_back({i,w.min_value});break;
        case RecoveredWidgetKind::Dropdown:d.values.push_back({i,PreviewChoiceValue{0}});break;
        case RecoveredWidgetKind::Range:d.values.push_back({i,RecoveredRangePreview{w.min_value,w.max_value}});break;
        case RecoveredWidgetKind::Color:d.values.push_back({i,PreviewColorValue{0xabcdef}});break;
        case RecoveredWidgetKind::MultiSelect:d.values.push_back({i,PreviewMultiValue{0}});break;
        case RecoveredWidgetKind::Text:d.values.push_back({i,std::string(u8"Test \u00e5 \U0001f600")});break;
        default:throw std::runtime_error("unexpected fixture kind");
        }
    }
    return d;
}
std::uint64_t checksum(std::string_view data) {
    std::uint64_t h=14695981039346656037ull;
    for(unsigned char c:data){h^=c;h*=1099511628211ull;}return h;
}
void recalculate(std::string& data) {
    const auto value=checksum(std::string_view(data).substr(0,data.size()-8));
    for(unsigned i=0;i<8;++i)data[data.size()-8+i]=static_cast<char>(value>>(8*i));
}
}
int main(int argc,char** argv){
 try {
#ifdef _WIN32
    if(argc>=2 && std::string(argv[1]).find("--r1282-child-")==0u)
        return r1282_child(argc,argv);
#else
    (void)argc;(void)argv;
#endif
    MenuState menu;
    const auto initial=encode_menu_preview_document(capture_local_preview(menu));
    CHECK(initial && decode_menu_preview_document(*initial));
    CHECK(menu_preview_catalog_fingerprint()!=0u);
    auto d=full_fixture();
    CHECK(d.values.size()==373u && menu_preview_document_valid(d));
    const auto encoded=encode_menu_preview_document(d);
    CHECK(encoded && encoded->size()<menu_preview_document_limit);
    auto parsed=decode_menu_preview_document(*encoded);
    CHECK(parsed && parsed->values.size()==373u && parsed->profiles.size()==3u);
    CHECK(encode_menu_preview_document(*parsed)==encoded);
    // R429: native GUI accepts these two nine-character key labels.
    // The identical labels must survive version-1 persistence and
    // transactional MenuState restoration (not just frame geometry).
    auto longBinds=*parsed;
    longBinds.profiles[1].bind="BACKSPACE";
    longBinds.profiles[2].bind="BACKSLASH";
    CHECK(menu_preview_document_valid(longBinds));
    const auto longBindsBytes=encode_menu_preview_document(longBinds);
    CHECK(longBindsBytes);
    const auto decodedLongBinds=decode_menu_preview_document(*longBindsBytes);
    CHECK(decodedLongBinds &&
          decodedLongBinds->profiles[1].bind=="BACKSPACE" &&
          decodedLongBinds->profiles[2].bind=="BACKSLASH");
    MenuState restoredLongBinds;
    CHECK(restoredLongBinds.restore_local_preview(*decodedLongBinds));
    CHECK(encode_menu_preview_document(capture_local_preview(restoredLongBinds))
          ==longBindsBytes);
    std::reverse(d.values.begin(),d.values.end());
    CHECK(encode_menu_preview_document(d)==encoded);
    // Import never changes runtime-model profile state, module preview enable,
    // allow-input policy or existing module-bind display values.
    MenuProfileBridge profile(menu);
    CHECK(menu.toggle_preview(0));
    menu.set_allow_input(true);
    const auto binds=menu.bind_previews();
    CHECK(menu.toggle_expanded(0));
    CHECK(menu.open_preview_dropdown(MenuDropdownKind::AimMode,0));
    CHECK(menu.restore_local_preview(*parsed));
    CHECK(!menu.dropdown_preview() && !menu.numeric_drag_preview());
    CHECK(menu.preview_enabled(0) && !profile.enabled(0));
    CHECK(menu.appearance().allow_input_while_open && menu.bind_previews()==binds);
    CHECK(menu.aim_preview_mode()==3 && menu.target_preview_mode()==1);
    CHECK(encode_menu_preview_document(capture_local_preview(menu))==encoded);
    CHECK(menu.select(MenuTab::Profiles));
    CHECK(menu.local_profiles().size()==3 && menu.focus_profile_name_preview());
    CHECK(menu.append_profile_name_preview("X"));
    CHECK(menu.restore_local_preview(*parsed));
    CHECK(!menu.profile_name_focused() && menu.profile_name_draft().empty());
    // ABI-neutral active color modal state is keyed by the original MenuState
    // address, not contained in its staged value copy. A valid import must
    // retire that picker so a later popup can open; a rejected import must
    // leave the current picker and all pending user edits intact.
    {
        MenuState pickerOwner;
        const auto& widgets=recovered_widget_catalog();
        std::size_t accent=widgets.size();
        for(std::size_t i=0;i<widgets.size();++i)
            if(widgets[i].kind==RecoveredWidgetKind::Color &&
               std::string_view(widgets[i].module)=="GUI" &&
               std::string_view(widgets[i].label)=="Accent color")
                accent=i;
        CHECK(accent<widgets.size());
        CHECK(pickerOwner.select(MenuTab::Visual));
        CHECK(pickerOwner.scroll_by(5)); // Visual GUI card #32 is now visible.
        CHECK(pickerOwner.page().front().catalog_index==32u);
        CHECK(pickerOwner.toggle_expanded(32u));
        CHECK(pickerOwner.open_recovered_color_popup(32u,accent));
        CHECK(pickerOwner.color_popup_model() &&
              pickerOwner.color_popup_model()->active());
        auto malformed=*parsed;
        malformed.accent_rgb=0x1000000u;
        CHECK(!pickerOwner.restore_local_preview(malformed));
        CHECK(pickerOwner.modal_input_owned() &&
              pickerOwner.color_popup_model() &&
              pickerOwner.color_popup_model()->active());
        CHECK(pickerOwner.restore_local_preview(*parsed));
        CHECK(!pickerOwner.dropdown_preview() &&
              !pickerOwner.color_popup_model() &&
              !pickerOwner.color_popup_owner() &&
              !pickerOwner.modal_input_owned());
        CHECK(pickerOwner.select(MenuTab::Visual));
        CHECK(pickerOwner.scroll_by(5));
        if(!pickerOwner.expanded(32u))
            CHECK(pickerOwner.toggle_expanded(32u));
        CHECK(pickerOwner.open_recovered_color_popup(32u,accent));
        CHECK(pickerOwner.close_color_popup(false));
    }

    // Copy/move must not inherit an active popup descriptor while its
    // actual picker and search text live at another MenuState address.
    // The source is not canceled by a copy; replacing a destination
    // retires that destination's previously active sidecar atomically.
    {
        const auto& widgets=recovered_widget_catalog();
        std::size_t accent=widgets.size();
        for(std::size_t i=0;i<widgets.size();++i)
            if(widgets[i].kind==RecoveredWidgetKind::Color &&
               std::string_view(widgets[i].module)=="GUI" &&
               std::string_view(widgets[i].label)=="Accent color")
                accent=i;
        CHECK(accent<widgets.size());
        const auto openPicker=[&](MenuState& owner) {
            if(owner.tab()!=MenuTab::Visual)
                CHECK(owner.select(MenuTab::Visual));
            if(owner.scroll()!=5u)CHECK(owner.scroll_by(
                5-static_cast<int>(owner.scroll())));
            if(!owner.expanded(32u))CHECK(owner.toggle_expanded(32u));
            CHECK(owner.open_recovered_color_popup(32u,accent));
            CHECK(owner.color_popup_model());
        };
        MenuState original;
        openPicker(original);
        CHECK(original.set_color_popup_hsl_channel(0u,0.2f));
        const auto originalPicker=original.color_popup_model();
        CHECK(originalPicker && originalPicker->active());
        MenuState copied(original);
        CHECK(!copied.modal_input_owned() && !copied.color_popup_owner() &&
              !copied.color_popup_model() && original.color_popup_model() &&
              original.color_popup_model()->active());
        CHECK(copied.appearance().accent_rgb==
              original.appearance().accent_rgb);
        CHECK(copied.tab()==original.tab() &&
              copied.expanded(32u)==original.expanded(32u));
        CHECK(copied.open_recovered_color_popup(32u,accent));
        MenuState replaced;
        openPicker(replaced);
        replaced=original;
        CHECK(!replaced.modal_input_owned() && !replaced.color_popup_model());
        CHECK(original.color_popup_model() && original.color_popup_model()->active());
        CHECK(replaced.open_recovered_color_popup(32u,accent));
        // Self-assignment is an identity operation, not a cancel.
        replaced=replaced;
        CHECK(replaced.color_popup_model() && replaced.color_popup_model()->active());
        MenuState moved(std::move(copied));
        CHECK(!moved.modal_input_owned() && !moved.color_popup_owner());
        CHECK(!copied.modal_input_owned() && !copied.color_popup_model());
        CHECK(moved.open_recovered_color_popup(32u,accent));
        MenuState movedInto;
        openPicker(movedInto);
        movedInto=std::move(moved);
        CHECK(!movedInto.modal_input_owned() && !movedInto.color_popup_model());
        CHECK(!moved.modal_input_owned() && !moved.color_popup_model());
        CHECK(movedInto.open_recovered_color_popup(32u,accent));
        movedInto=std::move(movedInto);
        CHECK(movedInto.color_popup_model() && movedInto.color_popup_model()->active());
        CHECK(movedInto.close_color_popup(false));
        CHECK(replaced.close_color_popup(false));
        CHECK(original.close_color_popup(false));
    }
    {
        const auto& modules=official_module_catalog();
        const auto& widgets=recovered_widget_catalog();
        std::size_t module=modules.size(),widget=widgets.size();
        for(std::size_t i=0;i<modules.size();++i)
            if(std::string_view(modules[i].name)=="Inv Manager")
                module=i;
        for(std::size_t i=0;i<widgets.size();++i)
            if(std::string_view(widgets[i].module)=="Inv Manager" &&
               std::string_view(widgets[i].label)=="Slot 1" &&
               widgets[i].kind==RecoveredWidgetKind::Dropdown)
                widget=i;
        CHECK(module<modules.size() && widget<widgets.size());
        const auto openSearch=[&](MenuState& owner) {
            if(owner.tab()!=MenuTab::Utility)
                CHECK(owner.select(MenuTab::Utility));
            while(owner.page().front().catalog_index!=module)
                CHECK(owner.scroll_by_visible(1,8));
            if(!owner.expanded(module))
                CHECK(owner.toggle_expanded(module));
            bool visible=false;
            for(unsigned page=0u;page<12u && !visible;++page){
                std::array<const RecoveredWidget*,5> pageWidgets{};
                CHECK(recovered_widget_visible_page(
                    "Inv Manager",owner.settings_offset(module),
                    static_cast<int>(owner.aim_preview_mode()),
                    static_cast<int>(owner.target_preview_mode()),pageWidgets));
                for(const auto* item:pageWidgets)
                    if(item==&widgets[widget])visible=true;
                if(!visible)CHECK(owner.change_settings_page(module,1));
            }
            CHECK(visible && owner.open_recovered_choice_preview(module,widget));
            CHECK(owner.append_search_preview_popup_text("GO"));
            CHECK(owner.search_preview_popup_query()=="GO");
        };
        MenuState source;
        openSearch(source);
        MenuState copied(source);
        CHECK(source.search_preview_popup_query()=="GO");
        CHECK(!copied.modal_input_owned() &&
              copied.search_preview_popup_query().empty());
        CHECK(copied.open_recovered_choice_preview(module,widget));
        CHECK(copied.search_preview_popup_query().empty());
        MenuState moveAssigned;
        openSearch(moveAssigned);
        moveAssigned=std::move(source);
        CHECK(!moveAssigned.modal_input_owned() &&
              !source.modal_input_owned() &&
              source.search_preview_popup_query().empty());
        CHECK(moveAssigned.open_recovered_choice_preview(module,widget));
        CHECK(moveAssigned.search_preview_popup_query().empty());
        CHECK(moveAssigned.close_preview_dropdown());
        CHECK(copied.close_preview_dropdown());
    }
    // A malformed import never partially changes the visible state.
    auto reject=[&](const MenuPreviewDocument& invalid){
        CHECK(!menu_preview_document_valid(invalid));
        CHECK(!encode_menu_preview_document(invalid));
        CHECK(!menu.restore_local_preview(invalid));
        CHECK(encode_menu_preview_document(capture_local_preview(menu))==encoded);
    };
    {auto x=*parsed;x.scale=std::numeric_limits<float>::quiet_NaN();reject(x);}
    {auto x=*parsed;x.accent_rgb=0x1000000u;reject(x);}
    {auto x=*parsed;x.target_mode=2;reject(x);}
    {auto x=*parsed;x.profiles[1].name="Default";reject(x);}
    {auto x=*parsed;x.profiles[1].name=" trailing ";reject(x);}
    {auto x=*parsed;x.profiles[0].description="wrong";reject(x);}
    {auto x=*parsed;x.profiles[1].bind="ABCDEFGHIJ";reject(x);}
    {auto x=*parsed;x.values.push_back(x.values.front());reject(x);}
    {auto x=*parsed;x.values[0].widget_index=385;reject(x);}
    {auto x=*parsed;x.values[0].value=PreviewColorValue{0};reject(x);}
    {auto x=*parsed;x.values.push_back({0,PreviewChoiceValue{0}});reject(x);}
    const auto reject_type=[&](std::size_t index,PreviewWidgetValue value){
        auto x=*parsed;bool found=false;
        for(auto& r:x.values)if(r.value.index()==index){r.value=value;found=true;break;}
        CHECK(found);reject(x);
    };
    reject_type(1,std::numeric_limits<float>::infinity());
    reject_type(2,PreviewChoiceValue{99});
    reject_type(3,RecoveredRangePreview{10,-10});
    reject_type(4,PreviewColorValue{0x1000000u});
    reject_type(5,PreviewMultiValue{0xffffffffu});
    reject_type(6,std::string(129,'x'));
    reject_type(6,std::string("\xc0\xaf",2));
    reject_type(6,std::string("a\0b",3));
    {auto x=*parsed;x.values.erase(std::remove_if(x.values.begin(),x.values.end(),
        [](const auto& r){return r.widget_index==4u;}),x.values.end());reject(x);}
    // Every persistable callsite must reject an out-of-range ID, a
    // duplicate record, and a deliberately mismatched value type.
    for(std::size_t i=0;i<parsed->values.size();++i) {
        auto x=*parsed;
        x.values[i].widget_index=385;
        CHECK(!menu_preview_document_valid(x));
        x=*parsed;
        x.values[i].value=x.values[i].value.index()==0?
            PreviewWidgetValue{std::string("wrong type")}:PreviewWidgetValue{false};
        CHECK(!menu_preview_document_valid(x));
        x=*parsed;
        x.values[i]=x.values[(i+1)%x.values.size()];
        CHECK(!menu_preview_document_valid(x));
    }
    // All eight dedicated mode combinations must preserve the entire
    // offline document across capture/restore and round-trip.
    for(unsigned a=0;a<4;++a)for(unsigned t=0;t<2;++t) {
        auto x=*parsed;x.aim_mode=a;x.target_mode=t;
        const auto data=encode_menu_preview_document(x);
        CHECK(data && menu.restore_local_preview(x));
        CHECK(encode_menu_preview_document(capture_local_preview(menu))==data);
        CHECK(decode_menu_preview_document(*data).has_value());
    }
    CHECK(menu.restore_local_preview(*parsed));
    // Exhaustively reject all truncated prefixes and single-byte flips
    // at representative positions. Re-sign forged version/catalog data
    // to exercise semantic guards rather than only the checksum.
    for(std::size_t n=0;n<encoded->size();++n)
        CHECK(!decode_menu_preview_document(std::string_view(*encoded).substr(0,n)));
    for(std::size_t i=0;i<encoded->size();i+=17) {
        auto x=*encoded;x[i]^=1;CHECK(!decode_menu_preview_document(x));
    }
    {auto x=*encoded;x[9]^=1;recalculate(x);CHECK(!decode_menu_preview_document(x));}
    {auto x=*encoded;x[13]^=1;recalculate(x);CHECK(!decode_menu_preview_document(x));}
    {auto x=*encoded;x[21]=2;recalculate(x);CHECK(!decode_menu_preview_document(x));}
    CHECK(!decode_menu_preview_document(std::string(menu_preview_document_limit+1,'x')));
    // Recalculate the non-cryptographic checksum after mutations, so
    // the decoder's structural checks are reached instead of bypassed.
    // Some mutations are legitimate other values; any admitted document
    // must round-trip canonically and remain valid under restoration.
    std::mt19937 rng(325);
    unsigned accepted=0,rejected=0;
    for(unsigned trial=0;trial<2048;++trial) {
        auto x=*encoded;
        const std::size_t pos=21u+(rng()%(x.size()-29u));
        x[pos]=static_cast<char>(static_cast<unsigned char>(x[pos])^
            static_cast<unsigned char>(1u+(rng()%255u)));
        recalculate(x);
        const auto decoded=decode_menu_preview_document(x);
        if(!decoded){++rejected;continue;}
        ++accepted;
        CHECK(menu_preview_document_valid(*decoded));
        const auto canonical=encode_menu_preview_document(*decoded);
        CHECK(canonical && decode_menu_preview_document(*canonical));
        CHECK(menu.restore_local_preview(*decoded));
        CHECK(encode_menu_preview_document(capture_local_preview(menu))==canonical);
    }
    CHECK(accepted>0 && rejected>0 && accepted+rejected==2048u);
    CHECK(menu.restore_local_preview(*parsed));
    std::cout<<"R325_RECHECKSUMMED_MUTATIONS_ACCEPTED="<<accepted
             <<" REJECTED="<<rejected<<'\n';
    Scratch scratch;
    // Shared local-file publisher: verify failure preserves the output and
    // existing filesystem object. No game state is involved.
    const auto raw=scratch.path/"local-prefs";
    std::string raw_read="unchanged";
    CHECK(prefs_file_io::create_new(raw,"1234"));
    CHECK(prefs_file_io::read(raw,4,raw_read) && raw_read=="1234");
    CHECK(!prefs_file_io::read(raw,3,raw_read) && raw_read=="1234");
    CHECK(!prefs_file_io::read(scratch.path,128,raw_read) && raw_read=="1234");
    CHECK(!prefs_file_io::replace(scratch.path,"replacement"));
    CHECK(fs::is_directory(scratch.path));
    CHECK(!prefs_file_io::replace(raw/"child","replacement"));
    CHECK(!prefs_file_io::create_new(raw,"replacement"));
    CHECK(prefs_file_io::read(raw,4,raw_read) && raw_read=="1234");
#ifndef _WIN32
    const auto fifo=scratch.path/"fifo";
    CHECK(::mkfifo(fifo.c_str(),0600)==0);
    CHECK(!prefs_file_io::read(fifo,128,raw_read) && raw_read=="1234");
    CHECK(!prefs_file_io::replace(fifo,"replacement"));
    CHECK(fs::is_fifo(fs::symlink_status(fifo)));
#endif
    const auto link=scratch.path/"local-link";
    std::error_code link_error;
    fs::create_symlink(raw,link,link_error);
    if(!link_error) {
        CHECK(!prefs_file_io::replace(link,"replacement"));
        CHECK(fs::is_symlink(fs::symlink_status(link)));
        CHECK(prefs_file_io::read(raw,4,raw_read) && raw_read=="1234");
    }
    const auto file=scratch.path/fs::u8path(u8"preview-\u00e5.swp");
    CHECK(create_menu_preview_document(file,*parsed));
    CHECK(!create_menu_preview_document(file,MenuPreviewDocument{}));
    CHECK(load_menu_preview_document(file));
    CHECK(encode_menu_preview_document(*load_menu_preview_document(file))==encoded);
    // Competing create-new calls cannot both publish, even if both start
    // before either destination exists. Retain the winning complete file.
    const auto race=scratch.path/"concurrent.swp";
    bool first=false,second=false;
    std::thread a([&]{first=create_menu_preview_document(race,*parsed);});
    std::thread b([&]{second=create_menu_preview_document(race,MenuPreviewDocument{});});
    a.join();b.join();
    CHECK(first!=second);
    const auto winner=load_menu_preview_document(race);
    CHECK(winner && encode_menu_preview_document(*winner)==(first?encoded:initial));
    // R1281: two cooperating replacement writers must serialize their
    // COMPLETE source-read / immutable-backup / destination-publication
    // transactions. If each independently backs up the same stale source,
    // a later successful replacement could destroy an unbacked version.
    // The test admits either scheduler order and verifies the exact
    // predecessor bytes in BOTH uniquely named backups.
    const auto linear=scratch.path/"linear-destination.swp";
    const auto backupA=scratch.path/"linear-A.bak";
    const auto backupB=scratch.path/"linear-B.bak";
    CHECK(create_menu_preview_document(linear,MenuPreviewDocument{}));
    MenuPreviewDocument aDoc=*parsed,bDoc=*parsed;
    bDoc.accent_rgb=0x654321u;
    const auto serializedA=encode_menu_preview_document(aDoc);
    const auto serializedB=encode_menu_preview_document(bDoc);
    CHECK(serializedA && serializedB && *serializedA!=*serializedB &&
          *serializedA!=*initial && *serializedB!=*initial);
    std::atomic<unsigned> arrived{0};
    std::atomic<bool> release{false};
    PreviewReplacementResult resultA=PreviewReplacementResult::invalid_document;
    PreviewReplacementResult resultB=PreviewReplacementResult::invalid_document;
    auto replaceWhenReleased=[&](const MenuPreviewDocument& doc,
                                 const fs::path& backup,
                                 PreviewReplacementResult& result) {
        arrived.fetch_add(1,std::memory_order_release);
        while(!release.load(std::memory_order_acquire))
            std::this_thread::yield();
        result=replace_menu_preview_document_with_backup(linear,backup,doc);
    };
    std::thread replaceA(replaceWhenReleased,std::cref(aDoc),
                         std::cref(backupA),std::ref(resultA));
    std::thread replaceB(replaceWhenReleased,std::cref(bDoc),
                         std::cref(backupB),std::ref(resultB));
    while(arrived.load(std::memory_order_acquire)<2u)
        std::this_thread::yield();
    release.store(true,std::memory_order_release);
    replaceA.join();replaceB.join();
    CHECK(resultA==PreviewReplacementResult::replaced &&
          resultB==PreviewReplacementResult::replaced);
    const auto finalDoc=load_menu_preview_document(linear);
    const auto oldA=load_menu_preview_document(backupA);
    const auto oldB=load_menu_preview_document(backupB);
    CHECK(finalDoc && oldA && oldB);
    const auto finalData=encode_menu_preview_document(*finalDoc);
    const auto priorA=encode_menu_preview_document(*oldA);
    const auto priorB=encode_menu_preview_document(*oldB);
    CHECK(finalData && priorA && priorB);
    if(*finalData==*serializedB) {
        CHECK(*priorA==*initial && *priorB==*serializedA);
    }else{
        CHECK(*finalData==*serializedA &&
              *priorB==*initial && *priorA==*serializedB);
    }
    // A published backup is immutable, even when the new document
    // is otherwise valid and its destination still exists.
    CHECK(replace_menu_preview_document_with_backup(linear,backupA,aDoc)
          ==PreviewReplacementResult::backup_not_published);
    CHECK(encode_menu_preview_document(*load_menu_preview_document(linear))
          ==finalData);
    std::cout<<"R1281_PREVIEW_BACKUP_REPLACEMENT_SERIAL_ORDER_PASS\\n";
#ifdef _WIN32
    // R1282: repeat the same predecessor-identity proof across REAL
    // independent Windows process boundaries. A process-local mutex
    // cannot satisfy this witness. Both children signal readiness after
    // loading their distinct inputs and wait on one parent-owned event.
    const auto srcPreviewA=scratch.path/"r1282-source-A.swp";
    const auto srcPreviewB=scratch.path/"r1282-source-B.swp";
    CHECK(create_menu_preview_document(srcPreviewA,aDoc) &&
          create_menu_preview_document(srcPreviewB,bDoc));
    for(unsigned round=0;round<2u;++round) {
        const auto suffix=std::to_string(round);
        const auto dst=scratch.path/("r1282-preview-"+suffix+".swp");
        const auto bA=scratch.path/("r1282-preview-"+suffix+"-A.bak");
        const auto bB=scratch.path/("r1282-preview-"+suffix+"-B.bak");
        CHECK(create_menu_preview_document(dst,MenuPreviewDocument{}));
        CHECK(r1282_process_pair("--r1282-child-preview",
                                 srcPreviewA,srcPreviewB,dst,bA,bB));
        const auto output=load_menu_preview_document(dst);
        const auto prevA=load_menu_preview_document(bA);
        const auto prevB=load_menu_preview_document(bB);
        CHECK(output && prevA && prevB);
        const auto result=encode_menu_preview_document(*output);
        const auto predecessorA=encode_menu_preview_document(*prevA);
        const auto predecessorB=encode_menu_preview_document(*prevB);
        CHECK(result && predecessorA && predecessorB);
        if(*result==*serializedB) {
            CHECK(*predecessorA==*initial &&
                  *predecessorB==*serializedA);
        } else {
            CHECK(*result==*serializedA &&
                  *predecessorB==*initial &&
                  *predecessorA==*serializedB);
        }
    }
    // A second independent persistence entrypoint previously held only
    // a process-local mutex: direct save_settings() calls can race the
    // GUI profile writer's .bak publication. Test the identical shared
    // gate using two real processes and the actual last-prior .bak slot.
    ClientSettings baseCfg{},aCfg{},bCfg{};
    aCfg.combat.auto_clicker_enabled=true;
    bCfg.no_slow_enabled=true;
    bCfg.no_slow.bow_multiplier=0.85f;
    const auto cfgA=serialize_settings(aCfg);
    const auto cfgB=serialize_settings(bCfg);
    const auto cfgInitial=serialize_settings(baseCfg);
    CHECK(cfgA!=cfgB && cfgInitial!=cfgA && cfgInitial!=cfgB);
    const auto srcProfileA=scratch.path/"r1282-source-A.conf";
    const auto srcProfileB=scratch.path/"r1282-source-B.conf";
    CHECK(save_settings(srcProfileA,aCfg) &&
          save_settings(srcProfileB,bCfg));
    for(unsigned round=0;round<2u;++round){
        const auto dst=scratch.path/(
            "r1282-profile-"+std::to_string(round)+".conf");
        CHECK(save_settings(dst,baseCfg));
        CHECK(r1282_process_pair("--r1282-child-profile",
                                 srcProfileA,srcProfileB,dst,
                                 scratch.path/"ignored-A",
                                 scratch.path/"ignored-B"));
        const auto final=load_settings(dst);
        auto backup=dst;backup+=".bak";
        const auto before=load_settings(backup);
        CHECK(final.valid && before.valid);
        const auto finalBytes=serialize_settings(final.settings);
        const auto beforeBytes=serialize_settings(before.settings);
        CHECK((finalBytes==cfgA && beforeBytes==cfgB) ||
              (finalBytes==cfgB && beforeBytes==cfgA));
    }
    std::cout<<"R1282_WINDOWS_SEPARATE_PROCESS_PREVIEW_AND_PROFILE_GATE_PASS\\n";
#endif
    auto bad=*parsed;bad.scale=0;
    CHECK(!save_menu_preview_document(file,bad));
    const auto still=load_menu_preview_document(file);
    CHECK(still && encode_menu_preview_document(*still)==encoded);
    CHECK(save_menu_preview_document(file,MenuPreviewDocument{}));
    CHECK(encode_menu_preview_document(*load_menu_preview_document(file))==initial);
    {std::ofstream out(file,std::ios::binary|std::ios::trunc);
     out<<std::string(menu_preview_document_limit+1,'x');}
    CHECK(!load_menu_preview_document(file));
    CHECK(!load_menu_preview_document(scratch.path/"missing"));
    CHECK(!save_menu_preview_document({},*parsed));
    CHECK(menu.restore_local_preview(MenuPreviewDocument{}));
    CHECK(encode_menu_preview_document(capture_local_preview(menu))==initial);
    CHECK(menu.preview_enabled(0) && menu.appearance().allow_input_while_open);
    std::cout<<"R324_ALL_385_WIDGET_CALLSITES_ACCOUNTED_373_GENERIC_10_DEDICATED_2_ACTIONS_EXCLUDED_PASS\n";
    std::cout<<"R324_OFFLINE_PREVIEW_DOCUMENT_TRANSACTION_AND_ROUNDTRIP_PASS\n";
    return 0;
 }catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}
}
