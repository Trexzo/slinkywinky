#include "slinkywinky/settings.hpp"
#include "prefs_file_io.hpp"
#include <cmath>
#include <iomanip>
#include <limits>
#include <locale>
#include <set>
#include <sstream>
#include <stdexcept>

namespace slinkywinky {
namespace {
constexpr std::size_t profile_limit=65536u;
std::string trim(std::string s) {
    const auto start = s.find_first_not_of(" \t\r\n");
    if (start == std::string::npos) return "";
    const auto end = s.find_last_not_of(" \t\r\n");
    return s.substr(start, end-start+1);
}
bool parse_bool(std::string s) {
    if (s == "true") return true;
    if (s == "false") return false;
    throw std::invalid_argument("expected true or false");
}
float parse_float(const std::string& s,float lo,float hi) {
    std::istringstream input(s);
    input.imbue(std::locale::classic());
    float value=0;
    if(!(input>>value) || !std::isfinite(value) || value<lo || value>hi)
        throw std::out_of_range("invalid numeric setting");
    input>>std::ws;
    if(!input.eof())throw std::out_of_range("invalid numeric setting");
    return value;
}
unsigned parse_uint(const std::string& s, unsigned lo, unsigned hi) {
    if (s.empty() || s[0] == '-') throw std::invalid_argument("negative setting");
    std::size_t consumed = 0;
    const auto value = std::stoul(s, &consumed);
    if (consumed != s.size() || value < lo || value > hi)
        throw std::out_of_range("invalid integral setting");
    return static_cast<unsigned>(value);
}
void put_bool(std::ostringstream& out, const char* name,bool b) { out<<name<<'='<<(b?"true":"false")<<'\n'; }
void put_float(std::ostringstream& out,const char* name,float v) {out<<name<<'='<<v<<'\n';}
}
SettingsResult parse_settings(const std::string& text) {
    if(text.size()>profile_limit || text.find('\0')!=std::string::npos)
        return {ClientSettings{},false,"profile exceeds size limit or contains NUL"};
    ClientSettings parsed;
    std::set<std::string> seen;
    std::istringstream stream(text);
    std::string line;
    std::size_t line_no = 0;
    try {
        while (std::getline(stream,line)) {
            ++line_no;
            line=trim(line);
            if (line.empty() || line[0]=='#') continue;
            const auto split=line.find('=');
            if (split==std::string::npos) throw std::invalid_argument("missing =");
            const std::string name=trim(line.substr(0,split));
            const std::string value=trim(line.substr(split+1));
            if (name.empty() || !seen.insert(name).second) throw std::invalid_argument("empty/duplicate setting");
            auto& c=parsed.combat;
            if(name=="version") parsed.version=parse_uint(value,1,1);
            else if(name=="auto_clicker_enabled") c.auto_clicker_enabled=parse_bool(value);
            else if(name=="clicks_per_second") c.clicks_per_second=parse_float(value,1,30);
            else if(name=="require_mouse_down") c.require_mouse_down=parse_bool(value);
            else if(name=="aim_enabled") c.aim_enabled=parse_bool(value);
            else if(name=="aim_range") c.aim_range=parse_float(value,0,6);
            else if(name=="aim_horizontal_speed") c.aim_horizontal_speed=parse_float(value,0,100);
            else if(name=="aim_vertical_speed") c.aim_vertical_speed=parse_float(value,0,100);
            else if(name=="aim_fov") c.aim_fov=parse_float(value,0,180);
            else if(name=="aim_requires_mouse") c.aim_requires_mouse=parse_bool(value);
            else if(name=="auto_block_enabled") c.auto_block_enabled=parse_bool(value);
            else if(name=="block_range") c.block_range=parse_float(value,0,6);
            else if(name=="block_requires_damage") c.block_requires_damage=parse_bool(value);
            else if(name=="block_max_hurt_time") c.block_max_hurt_time=parse_float(value,0,10);
            else if(name=="reach_enabled") c.reach_enabled=parse_bool(value);
            else if(name=="reach_distance") c.reach.distance=parse_float(value,0,6);
            else if(name=="reach_activation_ticks") c.reach.activation_ticks=parse_float(value,0,9);
            else if(name=="reach_require_sprint") c.reach.require_sprint=parse_bool(value);
            else if(name=="hit_select_enabled") c.hit_select_enabled=parse_bool(value);
            else if(name=="hit_select_min_hurt") c.hit_select_min_hurt=static_cast<int>(parse_uint(value,0,10));
            else if(name=="velocity_enabled") parsed.velocity.enabled=parse_bool(value);
            else if(name=="velocity_horizontal") parsed.velocity.horizontal=parse_float(value,0,1);
            else if(name=="velocity_vertical") parsed.velocity.vertical=parse_float(value,0,1);
            else if(name=="velocity_chance_percent") parsed.velocity.chance_percent=parse_float(value,0,100);
            else if(name=="sprint_enabled") parsed.sprint.enabled=parse_bool(value);
            else if(name=="sprint_inventory") parsed.sprint.allow_inventory=parse_bool(value);
            else if(name=="sprint_using_item") parsed.sprint.allow_using_item=parse_bool(value);
            else if(name=="sprint_backwards") parsed.sprint.allow_backwards=parse_bool(value);
            else if(name=="sprint_sideways") parsed.sprint.allow_sideways=parse_bool(value);
            else if(name=="strafe_enabled") parsed.strafe_enabled=parse_bool(value);
            else if(name=="strafe_hurt_limit") parsed.strafe.max_hurt_time=parse_float(value,0,500);
            else if(name=="strafe_air") parsed.strafe.strength_air=parse_float(value,0,1);
            else if(name=="strafe_jump") parsed.strafe.strength_jump=parse_float(value,0,1);
            else if(name=="strafe_ground") parsed.strafe.strength_ground=parse_float(value,0,1);
            else if(name=="strafe_weapon") parsed.strafe.require_weapon=parse_bool(value);
            else if(name=="fast_accel_enabled") parsed.fast_accel_enabled=parse_bool(value);
            else if(name=="fast_accel_strength") parsed.fast_accel.acceleration=parse_float(value,0,1);
            else if(name=="fast_accel_weapon") parsed.fast_accel.require_weapon=parse_bool(value);
            else if(name=="fast_accel_undamaged") parsed.fast_accel.require_not_damaged=parse_bool(value);
            else if(name=="safe_walk_enabled") parsed.safe_walk_enabled=parse_bool(value);
            else if(name=="safe_walk_look_down") parsed.safe_walk.require_looking_down=parse_bool(value);
            else if(name=="safe_walk_no_forward") parsed.safe_walk.require_not_forward=parse_bool(value);
            else if(name=="safe_walk_blocks") parsed.safe_walk.require_holding_blocks=parse_bool(value);
            else if(name=="safe_walk_multiplier") parsed.safe_walk.motion_multiplier=parse_float(value,0,1);
            else if(name=="null_move_enabled") parsed.null_move_enabled=parse_bool(value);
            else if(name=="instant_stop_enabled") parsed.instant_stop_enabled=parse_bool(value);
            else if(name=="keep_sprint_enabled") parsed.keep_sprint_enabled=parse_bool(value);
            else if(name=="keep_sprint_require_ground") parsed.keep_sprint_require_ground=parse_bool(value);
            else if(name=="keep_sprint_allow_reduce") parsed.keep_sprint_allow_reduce=parse_bool(value);
            else if(name=="keep_sprint_multiplier") parsed.keep_sprint_multiplier=parse_float(value,0,2);
            else if(name=="no_slow_enabled") parsed.no_slow_enabled=parse_bool(value);
            else if(name=="no_slow_bow_multiplier") parsed.no_slow.bow_multiplier=parse_float(value,0,2);
            else if(name=="no_slow_sword_multiplier") parsed.no_slow.sword_multiplier=parse_float(value,0,2);
            else if(name=="no_slow_consumable_multiplier") parsed.no_slow.consumable_multiplier=parse_float(value,0,2);
            else if(name=="no_hit_delay_enabled") parsed.no_hit_delay_enabled=parse_bool(value);
            else if(name=="no_hit_delay_mode") parsed.no_hit_delay_mode=parse_uint(value,0,1);
            else if(name=="item_use_fix_enabled") parsed.item_use_fix_enabled=parse_bool(value);
            else if(name=="no_use_delay_enabled") parsed.no_use_delay_enabled=parse_bool(value);
            else if(name=="no_use_delay_allow_desync") parsed.no_use_delay_allow_desync=parse_bool(value);
            else if(name=="no_item_release_enabled") parsed.no_item_release_enabled=parse_bool(value);
            else if(name=="no_item_release_mode") parsed.no_item_release_mode=parse_uint(value,0,2);
            else if(name=="ping_fix_enabled") parsed.ping_fix_enabled=parse_bool(value);
            else if(name=="backtrack_enabled") parsed.backtrack_enabled=parse_bool(value);
            else if(name=="backtrack_ms") parsed.backtrack_ms=parse_uint(value,0,1000);
            // Unknown keys deliberately ignored and never silently materialized.
        }
        if(!seen.count("version")) throw std::invalid_argument("missing version");
        return {parsed,true,{}};
    } catch(const std::exception& e) {
        return {ClientSettings{},false,"line "+std::to_string(line_no)+": "+e.what()};
    }
}
std::string serialize_settings(const ClientSettings& s) {
    std::ostringstream out;
    out.imbue(std::locale::classic());
    out<<std::setprecision(std::numeric_limits<float>::max_digits10);
    out<<"# SlinkyWinky standalone profile; no secrets or account data\n";
    // Never coerce an unsupported in-memory schema into a valid v1 file.
    out<<"version="<<s.version<<'\n';
    const auto& c=s.combat;
    put_bool(out,"auto_clicker_enabled",c.auto_clicker_enabled);
    put_float(out,"clicks_per_second",c.clicks_per_second);
    put_bool(out,"require_mouse_down",c.require_mouse_down);
    put_bool(out,"aim_enabled",c.aim_enabled);
    put_float(out,"aim_range",c.aim_range);
    put_float(out,"aim_horizontal_speed",c.aim_horizontal_speed);
    put_float(out,"aim_vertical_speed",c.aim_vertical_speed);
    put_float(out,"aim_fov",c.aim_fov);
    put_bool(out,"aim_requires_mouse",c.aim_requires_mouse);
    put_bool(out,"auto_block_enabled",c.auto_block_enabled);
    put_float(out,"block_range",c.block_range);
    put_bool(out,"block_requires_damage",c.block_requires_damage);
    put_float(out,"block_max_hurt_time",c.block_max_hurt_time);
    put_bool(out,"reach_enabled",c.reach_enabled);
    put_float(out,"reach_distance",c.reach.distance);
    put_float(out,"reach_activation_ticks",c.reach.activation_ticks);
    put_bool(out,"reach_require_sprint",c.reach.require_sprint);
    put_bool(out,"hit_select_enabled",c.hit_select_enabled);
    out<<"hit_select_min_hurt="<<c.hit_select_min_hurt<<'\n';
    put_bool(out,"velocity_enabled",s.velocity.enabled);
    put_float(out,"velocity_horizontal",s.velocity.horizontal);
    put_float(out,"velocity_vertical",s.velocity.vertical);
    put_float(out,"velocity_chance_percent",s.velocity.chance_percent);
    put_bool(out,"sprint_enabled",s.sprint.enabled);
    put_bool(out,"sprint_inventory",s.sprint.allow_inventory);
    put_bool(out,"sprint_using_item",s.sprint.allow_using_item);
    put_bool(out,"sprint_backwards",s.sprint.allow_backwards);
    put_bool(out,"sprint_sideways",s.sprint.allow_sideways);
    put_bool(out,"strafe_enabled",s.strafe_enabled);
    put_float(out,"strafe_hurt_limit",static_cast<float>(s.strafe.max_hurt_time));
    put_float(out,"strafe_air",static_cast<float>(s.strafe.strength_air));
    put_float(out,"strafe_jump",static_cast<float>(s.strafe.strength_jump));
    put_float(out,"strafe_ground",static_cast<float>(s.strafe.strength_ground));
    put_bool(out,"strafe_weapon",s.strafe.require_weapon);
    put_bool(out,"fast_accel_enabled",s.fast_accel_enabled);
    put_float(out,"fast_accel_strength",s.fast_accel.acceleration);
    put_bool(out,"fast_accel_weapon",s.fast_accel.require_weapon);
    put_bool(out,"fast_accel_undamaged",s.fast_accel.require_not_damaged);
    put_bool(out,"safe_walk_enabled",s.safe_walk_enabled);
    put_bool(out,"safe_walk_look_down",s.safe_walk.require_looking_down);
    put_bool(out,"safe_walk_no_forward",s.safe_walk.require_not_forward);
    put_bool(out,"safe_walk_blocks",s.safe_walk.require_holding_blocks);
    put_float(out,"safe_walk_multiplier",s.safe_walk.motion_multiplier);
    put_bool(out,"null_move_enabled",s.null_move_enabled);
    put_bool(out,"instant_stop_enabled",s.instant_stop_enabled);
    put_bool(out,"keep_sprint_enabled",s.keep_sprint_enabled);
    put_bool(out,"keep_sprint_require_ground",s.keep_sprint_require_ground);
    put_bool(out,"keep_sprint_allow_reduce",s.keep_sprint_allow_reduce);
    put_float(out,"keep_sprint_multiplier",s.keep_sprint_multiplier);
    put_bool(out,"no_slow_enabled",s.no_slow_enabled);
    put_float(out,"no_slow_bow_multiplier",s.no_slow.bow_multiplier);
    put_float(out,"no_slow_sword_multiplier",s.no_slow.sword_multiplier);
    put_float(out,"no_slow_consumable_multiplier",s.no_slow.consumable_multiplier);
    put_bool(out,"no_hit_delay_enabled",s.no_hit_delay_enabled);
    out<<"no_hit_delay_mode="<<s.no_hit_delay_mode<<'\n';
    put_bool(out,"item_use_fix_enabled",s.item_use_fix_enabled);
    put_bool(out,"no_use_delay_enabled",s.no_use_delay_enabled);
    put_bool(out,"no_use_delay_allow_desync",s.no_use_delay_allow_desync);
    put_bool(out,"no_item_release_enabled",s.no_item_release_enabled);
    out<<"no_item_release_mode="<<s.no_item_release_mode<<'\n';
    put_bool(out,"ping_fix_enabled",s.ping_fix_enabled);
    put_bool(out,"backtrack_enabled",s.backtrack_enabled);
    out<<"backtrack_ms="<<s.backtrack_ms<<'\n';
    return out.str();
}
SettingsResult load_settings(const std::filesystem::path& path) {
    try {
        std::string contents;
        if(!prefs_file_io::read(path,profile_limit,contents))
            return {ClientSettings{},false,"could not read bounded settings file"};
        return parse_settings(contents);
    } catch(const std::exception& e) {
        return {ClientSettings{},false,e.what()};
    }
}
bool save_settings(const std::filesystem::path& path, const ClientSettings& settings,
                   std::string* error) {
    try {
        if(path.empty())throw std::invalid_argument("empty profile path");
        const auto serialized=serialize_settings(settings);
        const auto validated=parse_settings(serialized);
        if(!validated.valid)
            throw std::invalid_argument("refusing to persist invalid settings: "+validated.error);
        // The entire read/validate/backup/replace transaction uses
        // the SAME cooperative document gate as StandalonePreviewApplication.
        // On Windows this spans independently running GUI/CLI processes.
        // It is reentrant for the already-admitted GUI owner. On POSIX it
        // remains process-local; uncooperative writers are not protected.
        prefs_file_io::DocumentWriteGate gate;
        if(!gate.acquired)
            throw std::runtime_error("profile publication gate unavailable");
        // Keep the last valid document as a backup using the same closed,
        // uniquely owned scratch-file publisher as the standalone GUI.
        // Never overwrite unreadable/corrupt input or an unrelated .tmp.
        // Backup and destination remain two distinct atomic publications,
        // not an all-or-nothing or crash-durable two-file transaction.
        if(std::filesystem::exists(path)) {
            std::string previous;
            if(!prefs_file_io::read(path,profile_limit,previous) ||
               !parse_settings(previous).valid)
                throw std::runtime_error("existing profile is invalid or unreadable; choose a different path");
            auto backup=path;
            backup += ".bak";
            if(!prefs_file_io::replace(backup,previous))
                throw std::runtime_error("profile backup publication failed");
        }
        if(!prefs_file_io::replace(path,serialized))
            throw std::runtime_error("profile publication failed");
        if(error)error->clear();
        return true;
    } catch(const std::exception& e) {
        if(error)*error=e.what();
        return false;
    }
}
} // namespace slinkywinky
