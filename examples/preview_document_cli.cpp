#include "slinkywinky/menu_preview_document.hpp"
#include <filesystem>
#include <iomanip>
#include <iostream>
#include <set>
#include <string_view>
using namespace slinkywinky;
namespace fs=std::filesystem;
namespace {
void usage() {
    std::cerr<<"Offline preview document tool (not a game configuration)\n"
             <<"  slinkywinky_preview_document create <output.swp>\n"
             <<"  slinkywinky_preview_document inspect <input.swp>\n"
             <<"  slinkywinky_preview_document copy <input.swp> <output.swp>\n"
             <<"  slinkywinky_preview_document replace-with-backup <input.swp> <destination.swp> <backup.swp>\n"
             <<"  slinkywinky_preview_document edit-appearance <input.swp> <output.swp>"
                " [compact=true|false] [wide=true|false] [scale=0.65..1.8] [accent=RRGGBB]\n";
}
bool edit_appearance(MenuPreviewDocument& doc,int argc,char** argv) {
    // Reuse the existing appearance schema validator. Keep document
    // profiles, widget overrides and runtime-excluded state untouched.
    MenuAppearance appearance;
    appearance.compact=doc.compact;appearance.wide=doc.wide;
    appearance.scale=doc.scale;appearance.accent_rgb=doc.accent_rgb;
    std::string serialized=serialize_menu_appearance(appearance);
    std::set<std::string> seen;
    for(int i=4;i<argc;++i) {
        const std::string arg(argv[i]);
        const auto eq=arg.find('=');
        if(eq==std::string::npos || arg.find_first_of("\r\n")!=std::string::npos)
            return false;
        const auto key=arg.substr(0,eq);
        if((key!="compact" && key!="wide" && key!="scale" && key!="accent") ||
           !seen.insert(key).second)return false;
        const auto start=serialized.find("\n"+key+"=");
        if(start==std::string::npos)return false;
        const auto end=serialized.find('\n',start+1);
        if(end==std::string::npos)return false;
        serialized.replace(start+1,end-start-1,arg);
    }
    if(!parse_menu_appearance(serialized,appearance))return false;
    doc.compact=appearance.compact;doc.wide=appearance.wide;
    doc.scale=appearance.scale;doc.accent_rgb=appearance.accent_rgb;
    return menu_preview_document_valid(doc);
}
int run(int argc,char** argv) {
    if(argc<3){usage();return 2;}
    const std::string_view command=argv[1];
    if(command=="create" && argc==3) {
        const fs::path output(argv[2]);
        if(!create_menu_preview_document(output,MenuPreviewDocument{})) {
            std::cerr<<"Could not create preview document; output must not already exist.\n";
            return 1;
        }
        std::cout<<"Created default offline preview document.\n";return 0;
    }
    if(command=="replace-with-backup" && argc==5) {
        const auto doc=load_menu_preview_document(fs::path(argv[2]));
        if(!doc){std::cerr<<"Invalid replacement document. No changes made.\n";return 1;}
        using Result=PreviewReplacementResult;
        const auto result=replace_menu_preview_document_with_backup(
            fs::path(argv[3]),fs::path(argv[4]),*doc);
        switch(result) {
        case Result::replaced:
            std::cout<<"Replaced offline document; prior bytes retained in backup.\n";return 0;
        case Result::invalid_document:
        case Result::invalid_destination:
            std::cerr<<"Invalid replacement or existing destination. No changes made.\n";return 1;
        case Result::backup_not_published:
            std::cerr<<"Backup could not be published; destination was not replaced.\n";return 1;
        case Result::replacement_failed_backup_retained:
            std::cerr<<"Replacement failed; backup retained.\n";return 1;
        }
        return 1;
    }
    if((command=="inspect" && argc==3)||(command=="copy" && argc==4)||
       (command=="edit-appearance" && argc>=5 && argc<=8)) {
        auto doc=load_menu_preview_document(fs::path(argv[2]));
        if(!doc){std::cerr<<"Invalid or incompatible preview document.\n";return 1;}
        if(command=="copy" || command=="edit-appearance") {
            if(command=="edit-appearance" && !edit_appearance(*doc,argc,argv)) {
                std::cerr<<"Invalid appearance edit. No output was created.\n";return 2;
            }
            const fs::path output(argv[3]);
            if(!create_menu_preview_document(output,*doc)) {
                std::cerr<<"Could not publish preview document; output must not already exist.\n";
                return 1;
            }
            std::cout<<"Created canonical offline preview document.\n";return 0;
        }
        // Summary intentionally excludes profile names and user-entered text.
        std::cout<<"format=1\ncatalog_fingerprint="<<std::hex
                 <<std::setw(16)<<std::setfill('0')<<menu_preview_catalog_fingerprint()
                 <<std::dec<<"\nprofiles="<<doc->profiles.size()
                 <<"\nwidget_overrides="<<doc->values.size()
                 <<"\ncompact="<<doc->compact<<"\nwide="<<doc->wide
                 <<"\nscale="<<doc->scale<<"\naccent="<<std::hex
                 <<std::setw(6)<<std::setfill('0')<<doc->accent_rgb<<std::dec
                 <<"\nruntime_settings=excluded\n";
        return 0;
    }
    usage();return 2;
}
}
int main(int argc,char** argv) {
    try{return run(argc,argv);}
    catch(const std::exception& e){std::cerr<<"Preview document operation failed: "<<e.what()<<'\n';return 1;}
}
