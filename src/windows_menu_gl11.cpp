#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include "slinkywinky/windows_menu_gl11.hpp"
#include "slinkywinky/menu_settings_vertical.hpp"
#include "slinkywinky/menu_setting_layout.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/menu_bitmap_font.hpp"
#include "slinkywinky/menu_utf8.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include "slinkywinky/menu_expander_geometry.hpp"
#include "slinkywinky/menu_bind_preview.hpp"
#include "slinkywinky/menu_color_modal_geometry.hpp"
#include "slinkywinky/menu_dropdown_geometry.hpp"
#include "slinkywinky/menu_unload_modal_geometry.hpp"
#include "slinkywinky/menu_visual_copy.hpp"
#include "slinkywinky/menu_profile_preview.hpp"
#include "slinkywinky/menu_profile_interaction_geometry.hpp"
#include "slinkywinky/menu_numeric_tooltip.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include "slinkywinky/windows_menu_system_font.hpp"
#include <GL/gl.h>
#include <algorithm>
#include <array>
#include <cstdio>
#include <cmath>
#include <cstdint>
#include <string_view>
#include <string>

namespace slinkywinky {
namespace {
bool stack_available(GLenum depth, GLenum capacity,
                     GLint minimum_depth) noexcept {
    GLint current=0, max=0;
    glGetIntegerv(depth,&current);
    glGetIntegerv(capacity,&max);
    return current>=minimum_depth && max>current;
}

// First-party opaque geometry and tiny ASCII bitmaps only. No textures,
// shaders, VBO, font files, framebuffer binding or game input.
void quad(float x,float y,float w,float h) noexcept {
    glBegin(GL_QUADS);
    glVertex2f(x,y);
    glVertex2f(x+w,y);
    glVertex2f(x+w,y+h);
    glVertex2f(x,y+h);
    glEnd();
}
// R149: visual-only nested opacity. Its RAII owner restores the factor
// even on an early render failure. GL state remains isolated by R67.
thread_local float visual_alpha=1.0f;
struct ScopedVisualAlpha {
    float previous;
    explicit ScopedVisualAlpha(float factor) noexcept :
        previous(visual_alpha) {
        visual_alpha*=std::clamp(factor,0.0f,1.0f);
    }
    ~ScopedVisualAlpha() noexcept {visual_alpha=previous;}
};
void rgba(std::uint32_t c,GLubyte alpha=255) noexcept {
    const auto adjusted=static_cast<GLubyte>(
        std::clamp(std::lround(static_cast<float>(alpha)*visual_alpha),
                   0l,255l));
    glColor4ub(static_cast<GLubyte>((c>>16)&255),
               static_cast<GLubyte>((c>>8)&255),
               static_cast<GLubyte>(c&255),adjusted);
}
void rgb(std::uint32_t c) noexcept {
    rgba(c);
}

// R113: rounded, antialiased-free GL1.1 geometry. The radius is clamped
// to prevent invalid vertices at narrow panels or tiny controls.
void round_rect(float x,float y,float w,float h,float radius) noexcept {
    if(w<=0 || h<=0)return;
    const float r=std::max(0.0f,std::min(radius,std::min(w,h)*0.5f));
    if(r<=0.01f){quad(x,y,w,h);return;}
    constexpr float pi=3.14159265358979323846f;
    constexpr int steps=6;
    const float cx[4]={x+w-r,x+w-r,x+r,x+r};
    const float cy[4]={y+r,y+h-r,y+h-r,y+r};
    glBegin(GL_TRIANGLE_FAN);
    glVertex2f(x+w*0.5f,y+h*0.5f);
    for(int corner=0;corner<4;++corner) {
        const float start=static_cast<float>(corner-1)*0.5f*pi;
        for(int step=0;step<=steps;++step) {
            const float a=start+static_cast<float>(step)*(0.5f*pi/steps);
            glVertex2f(cx[corner]+r*std::cos(a),
                       cy[corner]+r*std::sin(a));
        }
    }
    // Close the fan along its flat top. Without this final point the wedge
    // between the top corners was omitted, producing a diagonal cutout.
    glVertex2f(x+w-r,y);
    glEnd();
}
// R202: source candidate renders a 10px colored HSL knob with
// a thin dark outline. Fixed-function GL11, no textures or allocations.
void color_popup_knob(float x,float y,float radius,
                      std::uint32_t center) noexcept {
    constexpr float tau=6.2831853071795864769f;
    constexpr unsigned steps=32u;
    rgb(center);
    glBegin(GL_TRIANGLE_FAN);
    glVertex2f(x,y);
    for(unsigned i=0;i<=steps;++i) {
        const float angle=tau*static_cast<float>(i)/
                          static_cast<float>(steps);
        glVertex2f(x+radius*std::cos(angle),
                   y+radius*std::sin(angle));
    }
    glEnd();
    rgb(0x404040u);
    glLineWidth(2.0f);
    glBegin(GL_LINE_LOOP);
    for(unsigned i=0;i<steps;++i) {
        const float angle=tau*static_cast<float>(i)/
                          static_cast<float>(steps);
        glVertex2f(x+radius*std::cos(angle),
                   y+radius*std::sin(angle));
    }
    glEnd();
}
// R204: GL1.1 source-informed gradient with 5px quarter-circle
// clipping at the outer bar edges. Hue is six separately interpolated
// horizontal segments; S/L use NanoVG's diagonal full-bar gradient
// vector (x,y)->(x+w,y+h), approximated by per-vertex RGB interpolation.
// No stencil/depth/texture state, no GL11 client ABI changes.
bool color_popup_rounded_gradient(
        const MenuColorModalRect& bar,float t0,float t1,
        std::uint32_t from,std::uint32_t to,
        bool diagonal) noexcept {
    if(bar.width<=0.0f || bar.height<=0.0f ||
       t0<0.0f || t1>1.0f || t0>=t1)return false;
    const float start=bar.x+bar.width*t0;
    const float width=bar.width*(t1-t0);
    const int slices=std::max(
        1,static_cast<int>(std::ceil(width/1.25f)));
    const float denominator=bar.width*bar.width+
                            bar.height*bar.height;
    auto tint=[&](float x,float y) noexcept {
        const float t=std::clamp(diagonal?
            (((x-bar.x)*bar.width+
              (y-bar.y)*bar.height)/denominator):
            ((x-start)/width),0.0f,1.0f);
        auto lerp=[t](unsigned a,unsigned b) noexcept {
            return static_cast<std::uint32_t>(
                std::lround(static_cast<float>(a)+
                    (static_cast<float>(b)-static_cast<float>(a))*t));
        };
        const auto red=lerp((from>>16u)&255u,(to>>16u)&255u);
        const auto green=lerp((from>>8u)&255u,(to>>8u)&255u);
        const auto blue=lerp(from&255u,to&255u);
        rgb((red<<16u)|(green<<8u)|blue);
    };
    glShadeModel(GL_SMOOTH);
    glBegin(GL_QUADS);
    for(int i=0;i<slices;++i) {
        const float x0=start+width*static_cast<float>(i)/
                             static_cast<float>(slices);
        const float x1=start+width*static_cast<float>(i+1)/
                             static_cast<float>(slices);
        const auto s0=menu_color_bar_span(bar,x0);
        const auto s1=menu_color_bar_span(bar,x1);
        // The parent panel has already passed strict finite geometry.
        // All x positions here lie in the logical modal bar rectangle.
        if(!s0 || !s1){glEnd();return false;}
        tint(x0,s0->top);
        glVertex2f(x0,s0->top);
        tint(x0,s0->bottom);
        glVertex2f(x0,s0->bottom);
        tint(x1,s1->bottom);
        glVertex2f(x1,s1->bottom);
        tint(x1,s1->top);
        glVertex2f(x1,s1->top);
    }
    glEnd();
    return true;
}
// Legacy glyphs remain a deterministic fallback if a Windows font isn't
// available; the default is grayscale Segoe UI supplied by the local OS.
void text(std::string_view label,float x,float y,
          float fontPx,float maxWidth) noexcept {
    if(draw_menu_system_text(label,x,y,fontPx,maxWidth))return;
    const float pixelScale=fontPx/9.0f;
    if(pixelScale<=0.0f || maxWidth<5.0f*pixelScale)return;
    const float advance=6.0f*pixelScale;
    const float glyphWidth=5.0f*pixelScale;
    MenuDisplayScalars scalars(label);
    std::uint32_t point=0;
    std::size_t i=0;
    glBegin(GL_QUADS);
    while(scalars.next(point)) {
        const float offset=static_cast<float>(i++)*advance;
        if(offset+glyphWidth>maxWidth)break;
        const auto rows=menu_ascii_glyph(menu_ascii_display_scalar(point));
        for(unsigned row=0;row<7;++row) {
            for(unsigned col=0;col<5;++col) {
                if((rows[row]&(1u<<(4-col)))==0u)continue;
                const float left=x+offset+static_cast<float>(col)*pixelScale;
                const float top=y+static_cast<float>(row)*pixelScale;
                glVertex2f(left,top);
                glVertex2f(left+pixelScale,top);
                glVertex2f(left+pixelScale,top+pixelScale);
                glVertex2f(left,top+pixelScale);
            }
        }
    }
    glEnd();
}

// Fallback measurement uses the same scalar cap and advance as drawing.
float measure_preview_text(std::string_view label,float size) noexcept {
    const float measured=measure_menu_system_text(label,size);
    if(measured>0.0f || label.empty())return measured;
    if(!std::isfinite(size) || size<=0.0f || size>48.0f)return 0.0f;
    MenuDisplayScalars scalars(label);
    std::uint32_t point=0;
    std::size_t count=0;
    while(scalars.next(point))++count;
    return static_cast<float>(count)*6.0f*size/9.0f;
}

// Four independent, hand-drawn glyphs for the read-only profile preview.
// Not buttons: hit testing and keyboard navigation NEVER act on these.
void profile_action_glyph(
        unsigned kind,float x,float y,bool disabled=false) noexcept {
    rgba(kind==3?0xe74a50:0x9e9ea2,
         disabled?128u:255u);
    if(kind==0 || kind==1) {
        // Save/upload and load/download: tray, stem and arrow head.
        quad(x+2.0f,y+12.0f,12.0f,2.0f);
        quad(x+2.0f,y+9.0f,2.0f,4.0f);
        quad(x+12.0f,y+9.0f,2.0f,4.0f);
        quad(x+7.0f,y+3.0f,2.0f,8.0f);
        glBegin(GL_TRIANGLES);
        if(kind==0) {
            glVertex2f(x+3.0f,y+7.0f);
            glVertex2f(x+13.0f,y+7.0f);
            glVertex2f(x+8.0f,y+1.0f);
        } else {
            glVertex2f(x+3.0f,y+7.0f);
            glVertex2f(x+13.0f,y+7.0f);
            glVertex2f(x+8.0f,y+12.0f);
        }
        glEnd();
    } else if(kind==2) {
        // Folder with tab: its shape is fully first-party geometry.
        round_rect(x+1.0f,y+5.0f,15.0f,10.0f,2.0f);
        quad(x+2.0f,y+3.0f,7.0f,4.0f);
    } else {
        // Trash icon intentionally red and visually inert.
        round_rect(x+3.0f,y+5.0f,10.0f,10.0f,2.0f);
        quad(x+2.0f,y+3.0f,12.0f,2.0f);
        quad(x+6.0f,y+1.0f,4.0f,2.0f);
        rgba(0x161617,disabled?128u:255u);
        quad(x+6.0f,y+7.0f,1.0f,6.0f);
        quad(x+9.0f,y+7.0f,1.0f,6.0f);
    }
}

// R116: read-only representations of all eight recovered candidate widget
// kinds. They use first-party fixed-function geometry, never callbacks,
// filesystem actions, mouse capture, or gameplay state.
unsigned hex_digit(char c) noexcept {
    if(c>='0'&&c<='9')return static_cast<unsigned>(c-'0');
    if(c>='a'&&c<='f')return static_cast<unsigned>(c-'a'+10);
    if(c>='A'&&c<='F')return static_cast<unsigned>(c-'A'+10);
    return 0;
}
std::uint32_t preview_swatch(const char* s) noexcept {
    if(!s || s[0]!='#')return 0x707070u;
    std::uint32_t value=0;
    for(unsigned i=1;i<=6;++i) {
        if(!s[i])return 0x707070u;
        value=(value<<4)|hex_digit(s[i]);
    }
    return value;
}
void draw_recovered_widget(const RecoveredWidget& widget,
                           float x,float y,float cardWidth,
                           std::uint32_t accent,
                           std::string_view dropdownOverride={},
                           std::string_view multiOverride={},
                           std::optional<std::uint32_t> colorOverride={},
                           std::string_view textOverride={},
                           bool textFocused=false,
                           float booleanHover=0.0f,
                           bool dropdownClear=false)
                           noexcept {
    const auto column=menu_setting_column(x,cardWidth);
    const float controlX=column.x;
    const float controlW=column.width;
    const float labelW=std::max(14.0f,controlX-x-14.0f);
    rgb(0xc9c9c9);
    const float controlY=y+2.0f;
    // Match the recovered 20px flex row and centered 15px label.
    if(widget.kind!=RecoveredWidgetKind::Button)
        text(widget.label,x+8.0f,
             menu_control_center_text_y(controlY,20.0f,15.0f),
             15.0f,labelW);
    switch(widget.kind) {
        case RecoveredWidgetKind::Boolean: {
            const float bx=menu_setting_switch_x(column);
            rgb(widget.example_enabled?accent:
                menu_control_hover_tint(0x404040u,booleanHover));
            round_rect(bx,controlY,40.0f,20.0f,10.0f);
            rgb(0x141414);
            round_rect(bx+(widget.example_enabled?26.0f:6.0f),
                       controlY+6.0f,8.0f,8.0f,4.0f);
            break;
        }
        case RecoveredWidgetKind::Slider:
        case RecoveredWidgetKind::Range: {
            const float trackW=std::max(1.0f,controlW-2.0f);
            const float minV=widget.min_value,maxV=widget.max_value;
            const float denominator=maxV>minV?maxV-minV:1.0f;
            const float a=std::max(0.0f,std::min(1.0f,
                (widget.example_value-minV)/denominator));
            rgb(0x404040u);
            round_rect(controlX,controlY+8.0f,trackW,4.0f,2.0f);
            rgb(accent);
            if(widget.kind==RecoveredWidgetKind::Range) {
                const float b=std::max(0.0f,std::min(1.0f,
                    (widget.example_other-minV)/denominator));
                const float lo=std::min(a,b),hi=std::max(a,b);
                round_rect(controlX+trackW*lo,controlY+8.0f,
                           std::max(0.01f,trackW*(hi-lo)),4.0f,2.0f);
                // Source NanoVG knob is r6: 12px diameter.
                round_rect(controlX+trackW*b-6.0f,
                           controlY+4.0f,12.0f,12.0f,6.0f);
            } else
                round_rect(controlX,controlY+8.0f,
                           std::max(0.01f,trackW*a),4.0f,2.0f);
            round_rect(controlX+trackW*a-6.0f,
                       controlY+4.0f,12.0f,12.0f,6.0f);
            break;
        }
        case RecoveredWidgetKind::Dropdown:
        case RecoveredWidgetKind::MultiSelect:
        case RecoveredWidgetKind::Text: {
            rgb(widget.kind==RecoveredWidgetKind::Text && textFocused?
                accent:0x404040u);
            round_rect(controlX,controlY,controlW,20.0f,10.0f);
            rgb(0x141414u);
            round_rect(controlX+2.0f,controlY+2.0f,
                       controlW-4.0f,16.0f,8.0f);
            std::string_view label;
            if(widget.kind==RecoveredWidgetKind::Dropdown) {
                label=dropdownOverride.empty()?
                      std::string_view(widget.options):dropdownOverride;
                label=label.substr(0,label.find('|'));
            } else if(widget.kind==RecoveredWidgetKind::MultiSelect) {
                label=multiOverride.empty()?"Select options":multiOverride;
            } else label=textOverride.empty()?
                    std::string_view(widget.auxiliary):textOverride;
            rgb(widget.kind==RecoveredWidgetKind::Text &&
                !textOverride.empty()?0xDDDDDDu:0x999999u);
            text(label,controlX+6.0f,
                 menu_control_center_text_y(controlY,20.0f,15.0f),
                 15.0f,controlW-(dropdownClear?32.0f:12.0f));
            if(widget.kind==RecoveredWidgetKind::Dropdown &&
               dropdownClear) {
                // Pinned source large-optional X: rightmost 20x20.
                const float cx=controlX+controlW-20.0f;
                rgb(0x777777u);
                glLineWidth(1.5f);
                glBegin(GL_LINES);
                glVertex2f(cx+6.0f,controlY+6.0f);
                glVertex2f(cx+14.0f,controlY+14.0f);
                glVertex2f(cx+14.0f,controlY+6.0f);
                glVertex2f(cx+6.0f,controlY+14.0f);
                glEnd();
            }
            if(widget.kind==RecoveredWidgetKind::Text && textFocused) {
                const float measured=textOverride.empty()?0.0f:
                    measure_preview_text(textOverride,15.0f);
                const float xCaret=controlX+6.0f+
                    std::clamp(measured,0.0f,
                               std::max(0.0f,controlW-16.0f));
                rgb(accent);
                quad(xCaret,controlY+3.0f,1.0f,14.0f);
            }
            break;
        }
        case RecoveredWidgetKind::Color: {
            rgb(colorOverride.value_or(preview_swatch(widget.auxiliary)));
            round_rect(menu_setting_switch_x(column),controlY,
                       40.0f,20.0f,10.0f);
            break;
        }
        case RecoveredWidgetKind::Button: {
            // Recovered clickgui.tpl.html: row with a single full-width
            // .btn, 20px tall, radius 8, #404040, centered 15px label.
            // No source onclick exists for either Friends button.
            const float bx=x+8.0f;
            const float bw=std::max(16.0f,cardWidth-16.0f);
            rgb(0x404040u);
            round_rect(bx,controlY,bw,20.0f,8.0f);
            rgb(0xdddddd);
            const std::string_view label(widget.label);
            const float measured=measure_preview_text(label,15.0f);
            const float estimated=measured>0.0f?measured:
                static_cast<float>(label.size())*7.5f;
            const float tx=bx+std::max(8.0f,(bw-estimated)*0.5f);
            text(label,tx,
                 menu_control_center_text_y(controlY,20.0f,15.0f),
                 15.0f,std::max(2.0f,bx+bw-tx-8.0f));
            break;
        }
    }
}

/**
 * GL1.1 server/client attributes and the three fixed-function matrices.
 * No OpenGL call in the constructor may be made without the current WGL
 * context being checked by the outer function.
 */
class ScopedFixedFunctionState {
public:
    ScopedFixedFunctionState() noexcept {
        GLint current=0;
        glGetIntegerv(GL_MATRIX_MODE,&current);
        original_mode_=static_cast<GLenum>(current);
        if(original_mode_!=GL_MODELVIEW &&
           original_mode_!=GL_PROJECTION &&
           original_mode_!=GL_TEXTURE)
            return;
        // GL attribute stacks begin at depth 0; matrix stacks begin at 1.
        // Confusing these rejected a valid fresh WGL context.
        if(!stack_available(GL_ATTRIB_STACK_DEPTH,GL_MAX_ATTRIB_STACK_DEPTH,0) ||
           !stack_available(GL_CLIENT_ATTRIB_STACK_DEPTH,
                            GL_MAX_CLIENT_ATTRIB_STACK_DEPTH,0) ||
           !stack_available(GL_MODELVIEW_STACK_DEPTH,GL_MAX_MODELVIEW_STACK_DEPTH,1) ||
           !stack_available(GL_PROJECTION_STACK_DEPTH,GL_MAX_PROJECTION_STACK_DEPTH,1) ||
           !stack_available(GL_TEXTURE_STACK_DEPTH,GL_MAX_TEXTURE_STACK_DEPTH,1))
            return;
        glPushAttrib(GL_ALL_ATTRIB_BITS);
        server_=true;
        glPushClientAttrib(GL_CLIENT_ALL_ATTRIB_BITS);
        client_=true;
        glMatrixMode(GL_MODELVIEW);
        glPushMatrix();
        glMatrixMode(GL_PROJECTION);
        glPushMatrix();
        glMatrixMode(GL_TEXTURE);
        glPushMatrix();
        glMatrixMode(original_mode_);
        ready_=true;
    }
    bool ready() const noexcept {return ready_;}
    ~ScopedFixedFunctionState() noexcept {
        if(!server_)return;
        if(ready_) {
            glMatrixMode(GL_TEXTURE);
            glPopMatrix();
            glMatrixMode(GL_PROJECTION);
            glPopMatrix();
            glMatrixMode(GL_MODELVIEW);
            glPopMatrix();
            glMatrixMode(original_mode_);
        }
        if(client_)glPopClientAttrib();
        glPopAttrib();
    }
    ScopedFixedFunctionState(const ScopedFixedFunctionState&)=delete;
    ScopedFixedFunctionState& operator=(const ScopedFixedFunctionState&)=delete;
private:
    GLenum original_mode_=GL_MODELVIEW;
    bool server_=false;
    bool client_=false;
    bool ready_=false;
};
}

bool draw_menu_gl11(const MenuRenderFrame& frame,
                    HGLRC expected_context,HDC expected_dc,
                    MenuGL11Mode mode) noexcept {
    return draw_menu_gl11(frame,expected_context,expected_dc,mode,std::nullopt);
}
bool draw_menu_gl11(const MenuRenderFrame& frame,
                    HGLRC expected_context,HDC expected_dc,
                    MenuGL11Mode mode,
                    std::optional<std::size_t> focused_catalog_index) noexcept {
    return draw_menu_gl11(frame,expected_context,expected_dc,mode,
                          focused_catalog_index,nullptr);
}
bool draw_menu_gl11(const MenuRenderFrame& frame,
                    HGLRC expected_context,HDC expected_dc,
                    MenuGL11Mode mode,
                    std::optional<std::size_t> focused_catalog_index,
                    const MenuColorPopupPreview* color_popup) noexcept {
    // Never use a context inferred only from a PID. Require exact equality.
    if((mode!=MenuGL11Mode::StandalonePreview &&
        mode!=MenuGL11Mode::BoundedOverlay &&
        mode!=MenuGL11Mode::CompactOverlay) || !expected_context || !expected_dc ||
       wglGetCurrentContext()!=expected_context ||
       wglGetCurrentDC()!=expected_dc ||
       frame.epoch==0 || frame.sequence==0 ||
       frame.viewport_width<320 || frame.viewport_width>8192 ||
       frame.viewport_height<240 || frame.viewport_height>8192 ||
       frame.visible.size()>8 ||
       frame.tab==MenuTab::Count || frame.tab==MenuTab::Unload ||
       (frame.is_placeholder != (frame.tab==MenuTab::Profiles)))
        return false;
    for(const auto& item:frame.visible)
        if(item.catalog_index>=official_module_catalog().size() ||
           official_module_catalog()[item.catalog_index].tab!=frame.tab ||
           item.title!=official_module_catalog()[item.catalog_index].name)
            return false;
    // R515: a read-only native Sprint owner observation is NOT a native
    // GUI control handoff, even though its actual C++ source was checked.
    if(frame.original_sprint_readonly_paint) {
        const auto& sprint=*frame.original_sprint_readonly_paint;
        if(mode!=MenuGL11Mode::BoundedOverlay ||
           frame.tab!=MenuTab::Move || frame.is_placeholder ||
           !frame.native_owner_paint.empty() ||
           sprint.catalog_index!=25u ||
           sprint.source_sequence==0 || sprint.world_generation==0 ||
           sprint.requested_enabled || sprint.active_in_world)
            return false;
        unsigned matching=0;
        for(const auto& row:frame.visible)
            if(row.catalog_index==25u && row.title=="Sprint")
                ++matching;
        if(matching!=1u)return false;
    }
    if(frame.is_placeholder && !frame.visible.empty())return false;
    if(focused_catalog_index) {
        bool inVisiblePage=false;
        for(const auto& row:frame.visible)
            if(row.catalog_index==*focused_catalog_index)
                inVisiblePage=true;
        if(!inVisiblePage)return false; // No stale or forged focus index.
    }
    if(frame.parameters.size()>frame.visible.size())return false;
    for(std::size_t i=0;i<frame.parameters.size();++i) {
        const auto& parameter=frame.parameters[i];
        if(parameter.caption.empty() || parameter.caption.size()>48 ||
           !module_has_profile_setting(parameter.catalog_index) ||
           (parameter.numeric &&
              (!std::isfinite(parameter.value) ||
               !std::isfinite(parameter.minimum) ||
               !std::isfinite(parameter.maximum) ||
               parameter.maximum<=parameter.minimum ||
               parameter.value<parameter.minimum ||
               parameter.value>parameter.maximum)))
            return false;
        for(const unsigned char c:parameter.caption)
            if(c<32 || c>126)return false; // ASCII first-party bitmap only.
        bool matched=false;
        for(const auto& item:frame.visible)
            if(item.catalog_index==parameter.catalog_index && item.expanded)
                matched=true;
        if(!matched)return false;
        for(std::size_t j=0;j<i;++j)
            if(frame.parameters[j].catalog_index==parameter.catalog_index)
                return false;
    }
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(frame.viewport_width) ||
       viewport[3]!=static_cast<GLint>(frame.viewport_height))
        return false;
    const auto geometryMode=mode==MenuGL11Mode::StandalonePreview?
        MenuPanelMode::StandalonePreview:
        (mode==MenuGL11Mode::BoundedOverlay?
         MenuPanelMode::BoundedOverlay:MenuPanelMode::CompactOverlay);
    const auto panel=menu_panel_geometry(frame.viewport_width,frame.viewport_height,
        frame.appearance.wide,geometryMode);
    if(!panel || !menu_settings_offsets_valid(frame) ||
       !menu_profile_preview_valid(
            frame,panel->logical_width(),panel->logical_height()) ||
       (frame.visual_motion && !menu_visual_motion_valid(
            *frame.visual_motion,frame.tab,panel->logical_height())) ||
       (frame.control_motion && !menu_control_motion_valid(
            *frame.control_motion)))
        return false;
    // A forged standalone frame cannot request the new color popup unless
    // its extra first-party owner snapshot is explicitly supplied.
    if(frame.dropdown_preview &&
       frame.dropdown_preview->kind==MenuDropdownKind::ColorPicker &&
       (!color_popup || !color_popup->active()))return false;
    ScopedFixedFunctionState state;
    if(!state.ready())return false;
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_LIGHTING);
    glDisable(GL_TEXTURE_2D);
    glDisable(GL_CULL_FACE);
    glDisable(GL_FOG);
    glDisable(GL_ALPHA_TEST);

    const bool overlay=mode!=MenuGL11Mode::StandalonePreview;
    // R113: font antialiasing needs blending even in standalone previews.
    // Every modified GL flag, matrix and current color is independently
    // restored by ScopedFixedFunctionState.
    glEnable(GL_BLEND);
    glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    const unsigned paneWidth=panel->width;
    const unsigned paneHeight=panel->height;
    const unsigned paneLeft=panel->left;
    const unsigned paneTop=panel->top;
    if(overlay) {
        glEnable(GL_SCISSOR_TEST);
        glScissor(static_cast<GLint>(paneLeft),
                  static_cast<GLint>(frame.viewport_height-paneTop-paneHeight),
                  static_cast<GLsizei>(paneWidth),
                  static_cast<GLsizei>(paneHeight));
    } else glDisable(GL_SCISSOR_TEST);
    glMatrixMode(GL_PROJECTION);
    glLoadIdentity();
    glOrtho(0,static_cast<GLdouble>(frame.viewport_width),
            static_cast<GLdouble>(frame.viewport_height),0,-1,1);
    glMatrixMode(GL_MODELVIEW);
    glLoadIdentity();
    glTranslatef(static_cast<GLfloat>(paneLeft),
                 static_cast<GLfloat>(paneTop),0.0f);
    const float scale=panel->scale;
    if(scale!=1.0f)glScalef(scale,scale,1.0f);
    const float w=static_cast<float>(paneWidth)/scale;
    const float h=static_cast<float>(paneHeight)/scale;
    // Apply source .animate 250ms opening translation/fade only to this
    // optional display frame. The original frame/geometry is unchanged.
    const float openY=frame.visual_motion?
        frame.visual_motion->opening_offset_y:0.0f;
    const float openAlpha=frame.visual_motion?
        frame.visual_motion->opening_opacity:1.0f;
    ScopedVisualAlpha openFade(openAlpha);
    if(openY!=0.0f)glTranslatef(0.0f,openY,0.0f);
    rgba(0x303030,overlay?static_cast<GLubyte>(192):static_cast<GLubyte>(255));
    quad(0,0,w,h);
    // Real Slinky uses a slim rounded navigation bar, rather than a
    // large centered logo/title and an orange underline.
    rgb(0x141414);
    round_rect(menu_nav_x,menu_nav_y,w-2*menu_nav_x,
               menu_nav_height,menu_nav_radius);
    const float cell=menu_tab_width(w);
    const auto selected=static_cast<unsigned>(frame.tab);
    const float pill=frame.visual_motion?
        frame.visual_motion->tab_position:static_cast<float>(selected);
    if(selected<6u) {
        rgb(0x404040);
        round_rect(menu_nav_x+pill*cell+
                       menu_nav_selected_inset,
                   menu_nav_y+menu_nav_selected_inset,
                   cell-2.0f*menu_nav_selected_inset,
                   menu_nav_height-2.0f*menu_nav_selected_inset,14.0f);
    }
    for(unsigned i=0;i<7;++i) {
        const auto tab=static_cast<MenuTab>(i);
        std::string_view label=menu_tab_name(tab);
        const float fontPx=16.0f;
        const float textWidth=measure_preview_text(label,fontPx);
        const float fallbackWidth=label.size()*fontPx*0.62f;
        const float measured=textWidth>0?textWidth:fallbackWidth;
        const float left=menu_nav_x+static_cast<float>(i)*cell+
                         std::max(2.0f,(cell-measured)*0.5f);
        rgb(i==6?0xdd4747:0xdddddd);
        text(label,left,menu_nav_y+11.0f,fontPx,cell-4.0f);
    }


    // Source #page animation runs only on presentation. Pointer dispatch
    // is withheld by the WGL owner until this translation settles.
    const float pageY=frame.visual_motion?
        frame.visual_motion->page_offset_y:0.0f;
    {
    ScopedVisualAlpha pageFade(frame.visual_motion?
        frame.visual_motion->page_opacity:1.0f);
    if(pageY!=0.0f)glTranslatef(0.0f,pageY,0.0f);
    if(frame.is_placeholder) {
        // R115 source layout: genuine 430px-target card grid. Real session
        // snapshots contain only the actual native Default card. No file
        // operations, fake saved paths, or OS input are connected here.
        for(std::size_t i=0;i<frame.profile_cards.size();++i) {
            const auto& card=frame.profile_cards[i];
            const auto rect=menu_profile_card_rect(frame,w,i);
            rgb(0x141414);
            round_rect(rect.x,rect.y,rect.width,rect.height,
                       menu_card_radius);
            const float nameX=rect.x+8.0f;
            const float iconX=rect.x+rect.width-124.0f;
            const auto chip=menu_profile_bind_rect(frame,w,h,i);
            // The bind chip is the interactive owner of this space:
            // constrain the name text BEFORE drawing it, otherwise a
            // 28-byte name can paint across a long valid key label.
            const float titleWidth=std::max(
                30.0f,chip?
                chip->x-nameX-5.0f:iconX-nameX-45.0f);
            rgb(0xdddddd);
            text(card.name,nameX,rect.y+8.0f,16.0f,titleWidth);
            if(chip) {
                const bool capturing=frame.profile_bind_capture_index==i;
                const bool bound=!card.bind.empty()&&card.bind!="NONE";
                rgba(capturing?0x999999u:
                     (bound?frame.appearance.accent_rgb:0x999999u),38);
                round_rect(chip->x,chip->y,chip->width,20.0f,5.0f);
                rgb(capturing?0x999999u:
                    (bound?frame.appearance.accent_rgb:0x999999u));
                const std::string_view label=capturing?"PRESS A KEY...":
                    (card.bind.empty()?"NONE":
                     std::string_view{card.bind});
                text(label,chip->x+6.0f,
                     chip->y+3.0f,12.0f,chip->width-12.0f);
            }
            if(!card.description.empty() && !frame.appearance.compact) {
                rgb(0x999999);
                text(card.description,nameX,rect.y+40.0f,14.0f,
                     rect.width-16.0f);
            }
            for(unsigned action=0;action<4;++action)
                profile_action_glyph(action,iconX+action*32.0f,
                                     rect.y+10.0f,
                                     i==0u && (action==1u || action==3u));
        }
        const auto nameInput=menu_profile_input_rect(frame,w,h);
        const auto create=menu_profile_create_rect(frame,w,h);
        if(nameInput && create) {
            // Source candidate: transparent half-opacity two-row card.
            const float cardX=nameInput->x-8.0f;
            const float cardY=nameInput->y-8.0f;
            rgba(0x141414,128);
            round_rect(cardX,cardY,nameInput->width+16.0f,68.0f,20.0f);
            rgb(frame.profile_name_focused?frame.appearance.accent_rgb:
                0x404040u);
            round_rect(nameInput->x,nameInput->y,
                       nameInput->width,nameInput->height,10.0f);
            rgb(0x202020);
            round_rect(nameInput->x+2.0f,nameInput->y+2.0f,
                       nameInput->width-4.0f,16.0f,8.0f);
            const std::string_view displayed=frame.profile_name_draft.empty()?
                (frame.profile_name_taken?
                 "Profile name is taken.":"Profile name"):
                std::string_view(frame.profile_name_draft);
            rgb(frame.profile_name_draft.empty()?0x999999u:0xdddddd);
            text(displayed,nameInput->x+8.0f,nameInput->y+2.0f,
                 15.0f,nameInput->width-16.0f);
            if(frame.profile_name_focused) {
                const float measured=frame.profile_name_draft.empty()?0.0f:
                    measure_preview_text(frame.profile_name_draft,15.0f);
                rgb(frame.appearance.accent_rgb);
                quad(nameInput->x+8.0f+
                     std::clamp(measured,0.0f,nameInput->width-22.0f),
                     nameInput->y+3.0f,1.0f,14.0f);
            }
            rgb(0xdddddd);
            constexpr std::string_view label="CREATE NEW PROFILE";
            const float textW=measure_preview_text(label,15.0f);
            text(label,create->x+
                 std::max(8.0f,(create->width-textW)*0.5f),
                 create->y+2.0f,15.0f,create->width-12.0f);
        }
    }

    for(std::size_t i=0;i<frame.visible.size();++i) {
        const auto& item=frame.visible[i];
        const auto rect=menu_module_card_rect(frame,w,i);
        const float body=menu_row_body_height(frame);
        if(rect.y+rect.height>h-menu_panel_padding)continue;
        const float left=rect.x,right=rect.x+rect.width,y=rect.y;
        rgb(0x141414);
        round_rect(left,y,rect.width,rect.height,menu_card_radius);
        if(focused_catalog_index && item.catalog_index==*focused_catalog_index) {
            rgb(0x404040);
            round_rect(left,y,3.0f,rect.height,1.5f);
        }
        const bool supported=module_has_profile_setting(item.catalog_index);
        // R399: the native requested bit is a separate, source-published
        // render receipt. This does not grant local profile write authority.
        const auto nativeOwner=std::find_if(
            frame.native_owner_paint.begin(),frame.native_owner_paint.end(),
            [&item](const MenuNativeOwnerPaint& state){
                return state.catalog_index==item.catalog_index;
            });
        const bool nativePainted=nativeOwner!=frame.native_owner_paint.end();
        const bool observedReadOnlySprint=
            frame.original_sprint_readonly_paint &&
            item.catalog_index==
                frame.original_sprint_readonly_paint->catalog_index;
        const bool hasReferenceSettings=recovered_widget_count(item.title)>0;
        const bool expandHovered=frame.control_motion &&
            frame.control_motion->hovered_expand==item.catalog_index &&
            hasReferenceSettings;
        const float titleFont=16.0f;
        const float nameX=left+menu_card_inner_padding;
        const float titleLimit=std::max(20.0f,rect.width-108.0f);
        rgb(expandHovered && frame.appearance.compact?
            0xffffffu:0xdddddd);
        text(item.title,nameX,y+8.0f,titleFont,titleLimit);

        // R140: source-scoped key chip and independent HOLD badge.
        // This is the separate GL11 preview; game keybinding tables and
        // the Java8 Attach loader do not observe these values.
        const auto& bind=frame.bind_previews[item.catalog_index];
        const bool capturing=frame.bind_capture_index==
            item.catalog_index;
        const std::string keyText=capturing?"PRESS A KEY...":
            menu_bind_code_label(bind.code);
        const auto chips=menu_bind_chip_geometry(
            frame,w,h,i,item.catalog_index,keyText,capturing);
        if(chips) {
            rgba(capturing?0x999999:
                (bind.code?frame.appearance.accent_rgb:0x999999),38);
            round_rect(chips->key.x,chips->key.y,
                       chips->key.width,chips->key.height,5.0f);
            rgb(capturing?0x999999:
                (bind.code?frame.appearance.accent_rgb:0x999999));
            text(keyText,chips->key.x+6.0f,
                 chips->key.y+3.0f,12.0f,chips->key.width-12.0f);
            // The original chip appears on row hover or when HOLD is on.
            // First-party preview shows a bound HOLD chip persistently
            // until mouse-hover reporting is wired in a later visual gate.
            if(bind.code &&
               (bind.hold || frame.bind_hover_row==item.catalog_index)) {
                rgba(bind.hold?0xdddddd:0x999999,38);
                round_rect(chips->hold.x,chips->hold.y,
                           chips->hold.width,chips->hold.height,5.0f);
                rgb(bind.hold?0xdddddd:0x999999);
                text("HOLD",chips->hold.x+6.0f,
                     chips->hold.y+3.0f,12.0f,
                     chips->hold.width-12.0f);
            }
        }

        // WGL style mirrors source even for disabled/nonimplemented
        // modules. Mouse hit testing admits *only* native profile toggles.
        const bool hasSwitch=item.title!="GUI" &&
            item.title!="Weapons" && item.title!="Friends" &&
            item.title!="Teams";
        if(hasSwitch) {
            const bool active=nativePainted ?
                nativeOwner->requested_enabled :
                (observedReadOnlySprint ?
                    frame.original_sprint_readonly_paint->requested_enabled :
                    (supported&&item.preview_enabled));
            const float toggleX=right-menu_card_inner_padding-
                                menu_switch_width;
            const float toggleY=y+menu_card_inner_padding;
            rgb(active?frame.appearance.accent_rgb:0x404040);
            round_rect(toggleX,toggleY,40.0f,20.0f,10.0f);
            rgb(0x141414);
            round_rect(toggleX+(active?26.0f:6.0f),
                       toggleY+6.0f,8.0f,8.0f,4.0f);
        }
        // Candidate .exp is a flex row: text, 8px gap, then 20px icon.
        // No card-height transition exists in the recovered reference.
        const auto exp=menu_expander_geometry(frame,w,i);
        if(!frame.appearance.compact) {
            rgb(expandHovered?0xbbbbbbu:0x999999u);
            text(menu_preview_description(item.catalog_index),left+8.0f,
                 y+42.0f,14.0f,
                 exp?exp->text_width:std::max(10.0f,rect.width-16.0f));
        }
        if(exp) {
            const float expX=exp->plus_x,expY=exp->y;
            rgb(expandHovered?0x505050u:0x404040u);
            round_rect(expX,expY,20.0f,20.0f,5.0f);
            rgb(expandHovered?0xffffffu:0xdddddd);
            quad(expX+6.0f,expY+9.0f,8.0f,2.0f);
            if(!item.expanded)
                quad(expX+9.0f,expY+6.0f,2.0f,8.0f);
        }
        if(item.expanded) {
            // R123: selected read-only Aim mode chooses visible controls.
            // 385 source callsites remain available in the forensic catalog.
            std::array<const RecoveredWidget*,5> preview{};
            const std::size_t count=recovered_widget_visible_page(
                item.title.c_str(),item.settings_offset,
                static_cast<int>(frame.aim_preview_mode),
                static_cast<int>(frame.target_preview_mode),preview);
            const float settingY=y+body;
            rgb(0x999999);
            if(preview[0])
                text(preview[0]->group,left+8.0f,settingY+8.0f,
                     15.0f,rect.width-16.0f);
            else
                text("No recovered settings",left+8.0f,settingY+8.0f,
                     15.0f,rect.width-16.0f);
            for(std::size_t j=0;j<preview.size() && preview[j];++j) {
                if(j>0 && std::string_view(preview[j]->group)!=
                   std::string_view(preview[j-1]->group)) {
                    rgb(0x999999u);
                    text(preview[j]->group,left+8.0f,
                         settingY+menu_settings_section_text_offset(preview,j),
                         15.0f,rect.width-16.0f);
                }
                RecoveredWidget display=*preview[j]; // never edits catalog
                // R130: show the exact pointer-indexed Boolean sandbox
                // value, never mutate the source fixture or ClientSettings.
                if(item.catalog_index!=11u &&
                   display.kind==RecoveredWidgetKind::Boolean) {
                    const auto& all=recovered_widget_catalog();
                    const auto slot=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(slot<all.size() &&
                       frame.recovered_boolean_overrides[slot])
                        display.example_enabled=
                            *frame.recovered_boolean_overrides[slot];
                }
                // R132: immutable typed numeric presentation override.
                // Original fixture entries and gameplay settings stay
                // unchanged; the GL bar/knob read a release-quantized value.
                if(display.kind==RecoveredWidgetKind::Slider) {
                    const auto& all=recovered_widget_catalog();
                    const auto slot=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(slot<all.size() &&
                       frame.recovered_slider_overrides[slot])
                        display.example_value=
                            *frame.recovered_slider_overrides[slot];
                    if(slot<all.size() && frame.numeric_drag_preview &&
                       frame.numeric_drag_preview->catalog_index==
                           item.catalog_index &&
                       frame.numeric_drag_preview->widget_index==slot)
                        display.example_value=frame.numeric_drag_preview->lower;
                }
                if(display.kind==RecoveredWidgetKind::Range) {
                    const auto& all=recovered_widget_catalog();
                    const auto slot=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(slot<all.size() &&
                       frame.recovered_range_overrides[slot]) {
                        const auto& range=*frame.recovered_range_overrides[slot];
                        display.example_value=range.lower;
                        display.example_other=range.upper;
                    }
                    if(slot<all.size() && frame.numeric_drag_preview &&
                       frame.numeric_drag_preview->catalog_index==
                           item.catalog_index &&
                       frame.numeric_drag_preview->widget_index==slot) {
                        display.example_value=frame.numeric_drag_preview->lower;
                        display.example_other=frame.numeric_drag_preview->upper;
                    }
                }
                std::string_view selectedChoice;
                if(item.catalog_index==0 && frame.tab==MenuTab::Combat &&
                   display.kind==RecoveredWidgetKind::Dropdown &&
                   std::string_view(display.label)=="Mode") {
                    if(std::string_view(display.group)=="Aim") {
                        static constexpr const char* modes[]{
                            "Regular","Linear","Lock-on","Silent"
                        };
                        selectedChoice=modes[frame.aim_preview_mode];
                    } else if(std::string_view(display.group)=="Target") {
                        selectedChoice=frame.target_preview_mode==0?
                            "Single":"Switch";
                    }
                }
                if(item.catalog_index==11 &&
                   frame.tab==MenuTab::Combat) {
                    const auto control=item.settings_offset+j;
                    if(control==0)selectedChoice=
                        frame.piercing_preview.sort==0?
                            "Hurt time":"Health";
                    else if(control<=7)
                        display.example_enabled=
                            frame.piercing_preview.enabled[control-1];
                    if(control==frame.piercing_selected) {
                        rgb(frame.appearance.accent_rgb);
                        quad(left+2.0f,
                             settingY+menu_settings_control_offset(preview,j)+4.0f,
                             3.0f,13.0f);
                    }
                }
                if(display.kind==RecoveredWidgetKind::Dropdown &&
                   selectedChoice.empty()) {
                    const auto& all=recovered_widget_catalog();
                    const auto widgetIndex=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(widgetIndex<all.size()) {
                        const auto count=menu_source_choice_count(widgetIndex);
                        const float example=display.example_value;
                        if(count && std::isfinite(example) &&
                           example>=0.0f &&
                           example<static_cast<float>(count)) {
                            const auto selected=
                                frame.recovered_choice_overrides[widgetIndex]
                                .value_or(static_cast<unsigned>(example));
                            if(selected<count)
                                selectedChoice=menu_source_choice_label(
                                    widgetIndex,selected);
                        }
                    }
                }
                // R134: compact, source-listed selection summary.
                // Source option labels are held in a local string until
                // the immediate, non-retained GL11 draw call finishes.
                std::string multiCaption;
                if(display.kind==RecoveredWidgetKind::MultiSelect) {
                    const auto& all=recovered_widget_catalog();
                    const auto slot=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(slot<all.size()) {
                        const unsigned n=menu_source_multi_count(slot);
                        const std::uint32_t mask=
                            frame.recovered_multi_overrides[slot].value_or(0u);
                        for(unsigned k=0;k<n;++k) {
                            if(!(mask&(1u<<k)))continue;
                            const auto option=menu_source_multi_label(slot,k);
                            if(!multiCaption.empty())multiCaption+=", ";
                            if(multiCaption.size()+option.size()>120u) {
                                multiCaption+="...";break;
                            }
                            multiCaption.append(option.data(),option.size());
                        }
                    }
                }
                std::optional<std::uint32_t> colorOverride;
                if(display.kind==RecoveredWidgetKind::Color) {
                    const auto& all=recovered_widget_catalog();
                    const auto widgetIndex=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(widgetIndex<all.size())
                        colorOverride=frame.recovered_color_overrides[
                            widgetIndex];
                }
                std::string_view textOverride;
                bool textFocused=false;
                if(display.kind==RecoveredWidgetKind::Text) {
                    const auto& all=recovered_widget_catalog();
                    const auto widgetIndex=static_cast<std::size_t>(
                        preview[j]-all.data());
                    if(widgetIndex<all.size()) {
                        const auto it=std::find_if(
                            frame.recovered_text_overrides.begin(),
                            frame.recovered_text_overrides.end(),
                            [widgetIndex](const MenuRenderTextValue& entry){
                                return entry.widget_index==widgetIndex;});
                        if(it!=frame.recovered_text_overrides.end())
                            textOverride=it->value;
                        textFocused=frame.focused_text_widget==widgetIndex;
                    }
                }
                const auto visualWidgetIndex=static_cast<std::size_t>(
                    preview[j]-recovered_widget_catalog().data());
                const float hover=
                    frame.control_motion &&
                    frame.control_motion->hovered_boolean==visualWidgetIndex?
                    frame.control_motion->switch_hover_opacity:0.0f;
                const bool dropdownClear=
                    display.kind==RecoveredWidgetKind::Dropdown &&
                    menu_source_large_optional_choice(visualWidgetIndex) &&
                    menu_dropdown_clear_geometry(
                        frame,w,h,item.catalog_index,
                        visualWidgetIndex).has_value();
                draw_recovered_widget(display,left,
                    settingY+menu_settings_control_offset(preview,j)-2.0f,
                    rect.width,frame.appearance.accent_rgb,selectedChoice,
                    multiCaption,colorOverride,textOverride,textFocused,
                    hover,dropdownClear);
            }
            if(count>5) {
                char pagination[70]{};
                const std::size_t shown=std::min<std::size_t>(
                    5u,count-item.settings_offset);
                const std::size_t page=item.settings_offset/5u+1u;
                const std::size_t pages=(count+4u)/5u;
                std::snprintf(pagination,sizeof(pagination),
                    "PAGE %zu / %zu    CONTROLS %zu - %zu / %zu",
                    page,pages,item.settings_offset+1u,
                    item.settings_offset+shown,count);
                rgb(0x999999u);
                text(pagination,left+8.0f,
                     settingY+menu_settings_next_row_offset(preview,shown)+4.0f,
                     12.0f,rect.width-16.0f);
            }
        }
    }
    // R127: draw the source-shaped dropdown *after* cards so it floats
    // above later columns. This is a preview-only, immutable frame surface.
    if(frame.dropdown_preview &&
       frame.dropdown_preview->kind!=MenuDropdownKind::ColorPicker &&
       !(frame.dropdown_preview->kind==MenuDropdownKind::RecoveredChoice &&
         menu_source_large_optional_choice(
             frame.dropdown_preview->widget_index))) {
        ScopedVisualAlpha popupFade(frame.control_motion?
            frame.control_motion->popup_opacity:1.0f);
        const auto popup=menu_dropdown_popup_geometry(frame,w,h);
        if(!popup)return false;
        const float height=popup->row_height*popup->option_count;
        rgb(0x404040);
        round_rect(popup->x,popup->y,popup->width,height,10.0f);
        rgb(0x141414);
        round_rect(popup->x+2.0f,popup->y+2.0f,
                   popup->width-4.0f,height-4.0f,8.0f);
        for(unsigned i=0;i<popup->option_count;++i) {
            const float y=popup->y+popup->row_height*i;
            if(i>0u) {
                rgba(0x404040,128);
                quad(popup->x+2.0f,y,popup->width-4.0f,1.0f);
            }
            const unsigned absolute=popup->first_option+i;
            const auto label=menu_dropdown_option_label(
                frame.dropdown_preview->kind,absolute,
                frame.dropdown_preview->widget_index);
            const float measured=measure_preview_text(label,15.0f);
            const float fallback=static_cast<float>(label.size())*8.0f;
            const float left=popup->x+std::max(
                4.0f,(popup->width-(measured>0?measured:fallback))*0.5f);
            const bool selected=frame.dropdown_preview->kind==
                MenuDropdownKind::RecoveredMulti?
                (popup->selected_mask&(1u<<absolute))!=0u:
                absolute==popup->selected;
            rgb(selected?frame.appearance.accent_rgb:0x999999);
            text(label,left,
                 menu_control_center_text_y(y,popup->row_height,15.0f),
                 15.0f,popup->width-8.0f);
        }
        if(popup->total_options>popup->option_count) {
            // A small, source-neutral scrollbar for oversized recovered
            // lists; wheel moves this viewport, never the module page.
            const float track=height-12.0f;
            const float thumb=std::max(10.0f,track*
                static_cast<float>(popup->option_count)/
                static_cast<float>(popup->total_options));
            const unsigned maxOffset=
                popup->total_options-popup->option_count;
            const float ratio=maxOffset?
                static_cast<float>(
                    popup->first_option-popup->first_selectable_option)/
                    maxOffset:0.0f;
            rgb(0x505050);
            round_rect(popup->x+popup->width-6.0f,
                       popup->y+6.0f,3.0f,track,1.5f);
            rgb(frame.appearance.accent_rgb);
            round_rect(popup->x+popup->width-6.0f,
                       popup->y+6.0f+(track-thumb)*ratio,
                       3.0f,thumb,1.5f);
        }
    }
    // R227: pinned gui_popups.cpp kind=4 Select item modal. Its
    // search box and two 25px-column rows replace the temporary inline
    // six-row scroller for the original 10-option optional Slot 1 only.
    if(frame.dropdown_preview &&
       frame.dropdown_preview->kind==MenuDropdownKind::RecoveredChoice &&
       menu_source_large_optional_choice(
           frame.dropdown_preview->widget_index)) {
        ScopedVisualAlpha popupFade(frame.control_motion?
            frame.control_motion->popup_opacity:1.0f);
        const auto popup=menu_search_popup_geometry(frame,w,h);
        if(!popup)return false;
        rgb(0x141414u);
        round_rect(popup->panel.x,popup->panel.y,popup->panel.width,
                   popup->panel.height,20.0f);
        rgb(0xdddddd);
        text("Select item",popup->title.x,
             menu_control_center_text_y(
                 popup->title.y,popup->title.height,16.0f),
             16.0f,popup->title.width-28.0f);
        // Close X on the recovered 20px title-bar hit square.
        const float cx=popup->close.x,cy=popup->close.y;
        rgb(0x999999u);
        glLineWidth(2.0f);
        glBegin(GL_LINES);
        glVertex2f(cx+4.0f,cy+4.0f);
        glVertex2f(cx+16.0f,cy+16.0f);
        glVertex2f(cx+16.0f,cy+4.0f);
        glVertex2f(cx+4.0f,cy+16.0f);
        glEnd();
        rgb(0x404040u);
        round_rect(popup->field.x,popup->field.y,
                   popup->field.width,popup->field.height,8.0f);
        rgb(0x141414u);
        round_rect(popup->field.x+2.0f,popup->field.y+2.0f,
                   popup->field.width-4.0f,popup->field.height-4.0f,6.0f);
        // R228: original gui_popups.cpp draw_tracked_text paints the
        // actual edit_text (even empty) and its caret, never a fake
        // "Search..." placeholder. Keep the trailing typed text
        // visible when 100 source-accepted characters exceed the box.
        std::string_view visible=frame.dropdown_search_query;
        const float available=popup->field.width-18.0f;
        const auto width_of=[](std::string_view chars) noexcept {
            if(chars.empty())return 0.0f;
            const float native=measure_menu_system_text(chars,15.0f);
            return native>0.0f?native:
                static_cast<float>(chars.size())*8.0f;
        };
        if(width_of(visible)>available) {
            std::size_t lo=0u,hi=visible.size();
            // The measured suffix width is monotonic. Binary search
            // bounds GL/GDI work even for original's 100-char limit.
            while(lo<hi) {
                const std::size_t mid=lo+(hi-lo)/2u;
                if(width_of(visible.substr(mid))<=available)
                    hi=mid;
                else lo=mid+1u;
            }
            visible.remove_prefix(lo);
        }
        rgb(0xdddddd);
        text(visible,popup->field.x+8.0f,
             menu_control_center_text_y(
                 popup->field.y,popup->field.height,15.0f),
             15.0f,available);
        // The text caret is visible even for an empty or no-match
        // query, like the source tracked edit field.
        const float caretX=popup->field.x+8.0f+
            std::min(available-2.0f,width_of(visible)+1.0f);
        rgb(0x999999u);
        quad(caretX,popup->field.y+6.0f,
             1.0f,popup->field.height-12.0f);
        for(unsigned j=0u;j<popup->matches.count;++j) {
            const auto cell=popup->result_cell(j);
            const auto index=popup->matches.indices[j];
            const auto label=menu_source_choice_label(
                frame.dropdown_preview->widget_index,index);
            rgb(0xdddddd);
            text(label,cell.x+6.0f,
                 menu_control_center_text_y(cell.y,cell.height,16.0f),
                 16.0f,cell.width-12.0f);
        }
    }
    // R200: a real first-party GL11 modal layered above all source cards.
    // Geometry is shared with pointer hit tests. No Windows ChooseColor
    // dialog, JNI, Minecraft dispatch or external data is involved.
    if(frame.dropdown_preview &&
       frame.dropdown_preview->kind==MenuDropdownKind::ColorPicker) {
        const auto layout=menu_color_modal_geometry(w,h);
        if(!layout || !color_popup ||
           !color_popup->active())return false;
        const auto& picker=*color_popup;
        const auto rgbValue=picker.current();
        const auto slider=picker.hsl();
        const auto hex=picker.hex6();
        if(!rgbValue || !slider || !hex)return false;
        rgba(0x090909u,195);
        quad(0.0f,0.0f,w,h);
        rgb(0x404040u);
        round_rect(layout->outer.x-1.0f,layout->outer.y-1.0f,
                   layout->outer.width+2.0f,layout->outer.height+2.0f,14.0f);
        rgb(0x141414u);
        round_rect(layout->outer.x,layout->outer.y,
                   layout->outer.width,layout->outer.height,13.0f);
        // R202 native gui_popups.cpp: title row ends in a 20px
        // X. Closing that X commits the chosen local color preview.
        rgb(0xdddddd);
        text("Color picker",layout->outer.x+18.0f,
             layout->outer.y+14.0f,16.0f,layout->outer.width-58.0f);
        rgb(0x999999u);
        const auto& cross=layout->close;
        glLineWidth(2.0f);
        glBegin(GL_LINES);
        glVertex2f(cross.x+4.0f,cross.y+4.0f);
        glVertex2f(cross.x+cross.width-4.0f,
                   cross.y+cross.height-4.0f);
        glVertex2f(cross.x+cross.width-4.0f,cross.y+4.0f);
        glVertex2f(cross.x+4.0f,cross.y+cross.height-4.0f);
        glEnd();
        rgb(*rgbValue);
        round_rect(layout->preview.x,layout->preview.y,
                   layout->preview.width,layout->preview.height,5.0f);
        rgb(0x343434u);
        round_rect(layout->hex.x,layout->hex.y,
                   layout->hex.width,layout->hex.height,5.0f);
        rgb(0xdddddd);
        const std::string hexLabel=picker.hex_editing()?
            "#"+std::string(picker.hex_buffer())+"|":
            "#"+*hex;
        text(hexLabel,layout->hex.x+8.0f,layout->hex.y+4.0f,
             15.0f,layout->hex.width-16.0f);
        constexpr std::array<std::string_view,3> labels{{
            "Hue","Saturation","Lightness"}};
        for(unsigned row=0;row<3u;++row) {
            const auto& bar=layout->hsl[row];
            rgb(0xdddddd);
            text(labels[row],bar.x,bar.y-20.0f,14.0f,bar.width);
            // R204: the candidate native NanoVG uses a 5px quarter-
            // round at the hue bar's first/last sectors; Saturation and
            // Lightness use the same rounded, diagonally-graded tracks.
            // The shared vertical-span model clips only the color fill,
            // not the original source-indexed rectangular hit surface.
            const unsigned segments=row==0u?6u:1u;
            for(unsigned i=0;i<segments;++i) {
                auto a=*slider;
                auto b=*slider;
                const float left=static_cast<float>(i)/
                                 static_cast<float>(segments);
                const float right=static_cast<float>(i+1u)/
                                  static_cast<float>(segments);
                if(row==0u){a.hue=left;b.hue=right;}
                else if(row==1u){a.saturation=0.0f;b.saturation=1.0f;}
                else {a.lightness=0.0f;b.lightness=1.0f;}
                const auto c0=MenuColorPopupPreview::hsl_to_rgb(a);
                const auto c1=MenuColorPopupPreview::hsl_to_rgb(b);
                if(!c0 || !c1 ||
                   !color_popup_rounded_gradient(
                       bar,left,right,*c0,*c1,row!=0u))
                    return false;
            }
            // Native source uses a colored circular slider marker,
            // radius 10px, with a 2px #404040 outline.
            const float value=row==0u?slider->hue:
                (row==1u?slider->saturation:slider->lightness);
            const auto picked=MenuColorPopupPreview::hsl_to_rgb(*slider);
            if(!picked)return false;
            color_popup_knob(bar.x+10.0f+
                             (bar.width-20.0f)*value,
                             bar.y+bar.height*0.5f,10.0f,*picked);
        }
        rgb(0xdddddd);
        text("Recently used",layout->recent[0].x,
             layout->recent[0].y-17.0f,13.0f,
             layout->outer.width-36.0f);
        for(unsigned i=0;i<8u;++i) {
            const auto recent=picker.recent(i);
            if(!recent)return false;
            const auto& tile=layout->recent[i];
            // Source: 5px rounded swatch with hover-like grey border.
            rgb(0x404040u);
            round_rect(tile.x-1.0f,tile.y-1.0f,
                       tile.width+2.0f,tile.height+2.0f,5.0f);
            rgb(*recent);
            round_rect(tile.x,tile.y,tile.width,tile.height,5.0f);
        }
        // R202: no invented footer buttons. Original candidate's
        // color picker closes through its common title-bar X only.
    }
    // R128: the source-backed seventh tab displays only an inert modal.
    // The commercial client's unload operation is deliberately NOT wired.
    // R147: display candidate-source numeric tooltip above the active
    // visible knob (range uses endpoint midpoint). The reference's global
    // tooltip is pointer-events:none and drawn above cards. No game state.
    if((frame.numeric_hover || frame.numeric_drag_preview) &&
       !frame.dropdown_preview) {
        const auto tip=menu_numeric_tooltip_geometry(frame,w,h);
        if(tip) {
            rgb(0x404040u);
            round_rect(tip->x,tip->y,tip->width,tip->height,5.0f);
            rgb(0xdddddd);
            text(tip->label,tip->x+5.0f,tip->y+2.0f,14.0f,
                 tip->width-10.0f);
        }
    }
    // R145: source tooltip: 20px, radius 5, #404040, 5px padding,
    // 14px text, 28px above the hovered profile icon. The same geometry
    // validates hover ownership for both enabled and protected Default icons.
    if(frame.profile_icon_hover && !frame.profile_action_preview) {
        const auto tip=menu_profile_tooltip_rect(frame,w,h);
        if(tip) {
            const auto hover=*frame.profile_icon_hover;
            const auto label=menu_profile_icon_tooltip(
                hover.profile_index,hover.action);
            rgb(0x404040);
            round_rect(tip->x,tip->y,tip->width,tip->height,5.0f);
            rgb(0xdddddd);
            text(label,tip->x+5.0f,tip->y+2.0f,14.0f,
                 tip->width-10.0f);
        }
    }
    if(pageY!=0.0f)glTranslatef(0.0f,-pageY,0.0f);
    } // page fade ends; confirmation dialog lives above the moving page
    if(frame.profile_action_preview) {
        const auto modal=menu_profile_modal_geometry(frame,w,h);
        if(!modal)return false;
        rgba(0x303030,190);
        quad(0.0f,0.0f,w,h);
        rgb(0x141414);
        round_rect(modal->x,modal->y,modal->width,modal->height,20.0f);
        rgb(0xdddddd);
        text("Are you sure?",modal->x+8.0f,modal->y+10.0f,
             16.0f,modal->width-50.0f);
        rgb(0x999999);
        const auto question=menu_profile_action_question(frame);
        text(question,modal->x+8.0f,modal->y+42.0f,
             15.0f,modal->width-16.0f);
        rgb(0x404040);
        round_rect(modal->continue_x,modal->continue_y,
                   modal->continue_width,20.0f,8.0f);
        rgb(0xdddddd);
        const std::string_view label="Continue";
        const float textWidth=measure_preview_text(label,15.0f);
        text(label,modal->continue_x+
             std::max(8.0f,(modal->continue_width-textWidth)*0.5f),
             modal->continue_y+3.0f,15.0f,
             modal->continue_width-16.0f);
        rgb(0x999999);
        glLineWidth(2.0f);
        glBegin(GL_LINES);
        glVertex2f(modal->close_x+4.0f,modal->close_y+4.0f);
        glVertex2f(modal->close_x+16.0f,modal->close_y+16.0f);
        glVertex2f(modal->close_x+16.0f,modal->close_y+4.0f);
        glVertex2f(modal->close_x+4.0f,modal->close_y+16.0f);
        glEnd();
    }
    if(frame.unload_confirmation_preview) {
        const auto modal=menu_unload_modal_geometry(frame,w,h);
        if(!modal)return false;
        rgba(0x303030,190);
        quad(0.0f,0.0f,w,h);
        rgb(0x141414);
        round_rect(modal->x,modal->y,modal->width,modal->height,20.0f);
        rgb(0xdddddd);
        text("Are you sure?",modal->x+8.0f,modal->y+10.0f,
             16.0f,modal->width-50.0f);
        rgb(0x999999);
        text("Unload Slinky?",modal->x+8.0f,modal->y+42.0f,
             15.0f,modal->width-16.0f);
        rgb(0x404040);
        round_rect(modal->continue_x,modal->continue_y,
                   modal->continue_width,20.0f,8.0f);
        rgb(0xdddddd);
        const std::string_view action="Continue (preview only)";
        const float measured=measure_preview_text(action,15.0f);
        text(action,modal->continue_x+
            std::max(8.0f,(modal->continue_width-measured)*0.5f),
            modal->continue_y+3.0f,15.0f,
            modal->continue_width-16.0f);
        // The reference uses a 2px gray cross at the right of the title.
        rgb(0x999999);
        glLineWidth(2.0f);
        glBegin(GL_LINES);
        glVertex2f(modal->close_x+4.0f,modal->close_y+4.0f);
        glVertex2f(modal->close_x+16.0f,modal->close_y+16.0f);
        glVertex2f(modal->close_x+16.0f,modal->close_y+4.0f);
        glVertex2f(modal->close_x+4.0f,modal->close_y+16.0f);
        glEnd();
    }
    // We intentionally avoid altering GL_VIEWPORT, FBO, shader, texture
    // selection or app-managed caches; state restoration is GL1.1 only.
    return true;
}
// R207: real first-party WGL ArrayList drawing path, isolated from both
// the menu's demo enable flags and unverified Minecraft live hooks.
// Chat 2's ModuleControlState version-1 owner snapshot is the intended
// future source; this renderer takes only a bounded copy of that state.
bool draw_module_arraylist_gl11(
        const ModuleArrayListSnapshot& snapshot,
        HGLRC expected_context,HDC expected_dc,
        unsigned viewport_width,unsigned viewport_height,
        std::uint32_t accent_rgb) noexcept {
    if(!expected_context || !expected_dc ||
       viewport_width<320u || viewport_width>8192u ||
       viewport_height<240u || viewport_height>8192u ||
       accent_rgb>0xFFFFFFu ||
       wglGetCurrentContext()!=expected_context ||
       wglGetCurrentDC()!=expected_dc)
        return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(viewport_width) ||
       viewport[3]!=static_cast<GLint>(viewport_height))
        return false;
    std::optional<ModuleArrayListDisplay> display;
    try {display=make_module_arraylist_display(snapshot);}
    catch(...) {return false;}
    if(!display)return false;
    if(display->active_names.empty())return true;
    struct Label {
        std::string_view name{};
        float width=0.0f;
    };
    std::array<Label,66> labels{};
    if(display->active_names.size()>labels.size())return false;
    for(std::size_t i=0;i<display->active_names.size();++i) {
        const auto& name=display->active_names[i];
        const float measured=measure_menu_system_text(name,14.0f);
        labels[i]={name,measured>0.0f?measured:
                    static_cast<float>(name.size())*9.0f};
        if(!std::isfinite(labels[i].width) ||
           labels[i].width<=0.0f ||
           labels[i].width>static_cast<float>(viewport_width)-36.0f)
            return false;
    }
    std::sort(labels.begin(),labels.begin()+display->active_names.size(),
        [](const Label& a,const Label& b){
            return a.width==b.width?a.name<b.name:a.width>b.width;
        });
    ScopedFixedFunctionState state;
    if(!state.ready())return false;
    glDisable(GL_DEPTH_TEST);
    glDisable(GL_SCISSOR_TEST);
    glDisable(GL_LIGHTING);
    glDisable(GL_TEXTURE_2D);
    glDisable(GL_ALPHA_TEST);
    glDisable(GL_FOG);
    glDisable(GL_CULL_FACE);
    glEnable(GL_BLEND);
    glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
    glMatrixMode(GL_PROJECTION);
    glLoadIdentity();
    glOrtho(0,static_cast<GLdouble>(viewport_width),
            static_cast<GLdouble>(viewport_height),0,-1,1);
    glMatrixMode(GL_MODELVIEW);
    glLoadIdentity();
    glMatrixMode(GL_TEXTURE);
    glLoadIdentity();
    glMatrixMode(GL_MODELVIEW);
    const std::size_t limit=std::min<std::size_t>(
        display->active_names.size(),(viewport_height-12u)/20u);
    const float right=static_cast<float>(viewport_width)-8.0f;
    for(std::size_t i=0;i<limit;++i) {
        const auto& label=labels[i];
        const float rowY=8.0f+static_cast<float>(i)*20.0f;
        const float rowW=label.width+17.0f;
        const float rowX=right-rowW;
        rgba(0x101014u,180u);
        quad(rowX,rowY,rowW,19.0f);
        // R219: the 3px accent is explicitly opaque first-party geometry.
        // Some Windows WGL software/PFD paths round an alpha=255 SRC_ALPHA
        // blend against the underlying panel (F35D12 -> F05B10). Draw just
        // this solid strip without blending, then restore HUD alpha blending
        // for its glyphs and later rows. ScopedFixedFunctionState restores
        // the caller's ORIGINAL enable/func when the HUD returns.
        glDisable(GL_BLEND);
        rgb(accent_rgb);
        quad(right-3.0f,rowY,3.0f,19.0f);
        glEnable(GL_BLEND);
        rgb(0xFFFFFFu);
        text(label.name,rowX+7.0f,rowY+2.0f,14.0f,
             label.width+2.0f);
    }
    // The first-party renderer deliberately does NOT pretend a
    // requested-only menu toggle is active. No input, control or command
    // generation occurs here, including during drawing and unload.
    return true;
}
} // namespace slinkywinky
