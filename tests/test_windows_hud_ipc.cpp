#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include "slinkywinky/windows_hud_ipc.hpp"
#include <stdexcept>
#include <iostream>
#include <cstdint>
#include <atomic>
#include <cwchar>
#include <string>
#include <thread>
#define CHECK(c) do { if(!(c)) throw std::runtime_error("IPC test failed: " #c); } while(false)
using namespace slinkywinky;

// Test-only mirror of the immutable v1 wire. Deliberately never compiled
// into the publisher; verifies replay rejection without adding a test hook.
struct TestHudWire {
    std::uint32_t tag, revision, pid, active;
    std::uint64_t beat_ms;
    double fields[10];
};
static_assert(sizeof(TestHudWire)==104, "Pinned HUD wire ABI must not change");

int reader_child(DWORD pid,bool javaOrigin) {
    HudIpcReader reader;
    if(!reader.connect(pid))return 2;
    auto status=reader.read();
    if(javaOrigin) {
        // The JVM publisher is intentionally nonblocking. A child process
        // can race one held mutex or host scheduling quantum. Poll only this
        // disposable reader, for at most two seconds, while the parent keeps
        // publishing fresh, monotonically numbered zero-action observations.
        const ULONGLONG deadline=GetTickCount64()+2000u;
        while(!status && GetTickCount64()<deadline) {
            Sleep(10u);
            status=reader.read();
        }
    }
    if(!status)return 3;
    if(javaOrigin) {
        // Java8 smoke publisher may have refreshed its safe observation
        // while this process was being scheduled. Accept only the exact
        // bounded first-party sequence/time relationship, never stale data.
        const auto seq=status->sequence;
        if(seq<1 || seq>161 || status->status.valid_ticks!=seq ||
           status->status.generation!=1 ||
           status->status.time_ms!=1000u+50u*(seq-1u))
            return 3;
        return status->status.flags==0 &&
               status->status.target_distance==0 ? 0 : 4;
    }
    // Original standalone fixture remains pinned to one exact observation.
    if(status->sequence!=1 || status->status.valid_ticks!=1)return 3;
    return status->status.target_distance==3.25 ? 0 : 5;
}
int wmain(int argc,wchar_t** argv) try {
    if(argc==3 && (std::wstring(argv[1])==L"--reader" ||
                   std::wstring(argv[1])==L"--java-reader"))
        return reader_child(static_cast<DWORD>(std::wcstoul(argv[2],nullptr,10)),
                            std::wstring(argv[1])==L"--java-reader");
    CHECK(argc==1);
    const auto pid=GetCurrentProcessId();
    HudIpcReader reader;
    CHECK(!reader.connect(pid)); // Not yet opted in.
    HudIpcPublisher publisher;
    CHECK(!publisher.open(pid+1)); // Wrong process ID cannot publish.
    CHECK(publisher.open(pid));
    HudIpcPublisher competitor;
    CHECK(!competitor.open(pid));
    CHECK(reader.connect(pid));
    CHECK(!reader.read()); // No initial status.
    ObservationStatus status{};
    status.valid_ticks=1;
    status.generation=1;
    status.time_ms=1000;
    status.flags=7;
    status.eye_y=65.62;
    status.yaw=42;
    status.pitch=-8;
    status.target_distance=3.25;
    CHECK(publisher.publish({status,1}));
    auto view=reader.read();
    CHECK(view && view->sequence==1 &&
          view->status.target_distance==3.25);
    CHECK(reader.read() && reader.read()->sequence==1);
    CHECK(!publisher.publish({status,1})); // No duplicate publication.
    CHECK(!publisher.publish({status,2})); // New sequence, old accepted tick.

    wchar_t executable[MAX_PATH]{};
    CHECK(GetModuleFileNameW(nullptr,executable,MAX_PATH)>0);
    std::wstring command=L"\""+std::wstring(executable)+
                         L"\" --reader "+std::to_wstring(pid);
    STARTUPINFOW startup{};startup.cb=sizeof(startup);
    PROCESS_INFORMATION child{};
    CHECK(CreateProcessW(nullptr,&command[0],nullptr,nullptr,FALSE,
                          CREATE_NO_WINDOW,nullptr,nullptr,&startup,&child));
    CHECK(WaitForSingleObject(child.hProcess,5000)==WAIT_OBJECT_0);
    DWORD exitCode=999;
    CHECK(GetExitCodeProcess(child.hProcess,&exitCode));
    CloseHandle(child.hThread);CloseHandle(child.hProcess);
    CHECK(exitCode==0); // Real cross-process read validated.

    status.valid_ticks=2;
    status.time_ms=1050;
    status.flags=3;
    status.target_distance=0;
    CHECK(publisher.publish({status,2}));
    view=reader.read();
    CHECK(view && view->sequence==2 &&
          view->status.flags==3 && view->status.target_distance==0);
    CHECK(!publisher.publish({status,2})); // Duplicate sequence.
    ObservationStatus backward=status;
    backward.time_ms=1049;
    backward.valid_ticks=3;
    CHECK(!publisher.publish({backward,3})); // No source clock rewind.
    backward=status;
    backward.generation=0;
    backward.valid_ticks=3;
    CHECK(!publisher.publish({backward,3}));
    backward=status;
    backward.session_transitions=9007199254740992ull;
    backward.valid_ticks=3;
    CHECK(!publisher.publish({backward,3})); // Cannot round a wire counter.
    backward=status;
    backward.time_ms=9007199254740992ull;
    backward.valid_ticks=3;
    CHECK(!publisher.publish({backward,3}));
    // Corrupt observations are rejected without disturbing the last frame.
    status.target_distance=-1;
    CHECK(!publisher.publish({status,3}));
    CHECK(reader.read() && reader.read()->sequence==2);
    status.target_distance=0;

    // Deterministically simulate a process/thread exiting while holding the
    // named mutex. Windows grants the subsequent waiter WAIT_ABANDONED and
    // mutex ownership simultaneously; neither reader nor writer may leak it.
    const std::wstring mutexName=L"Local\\SlinkyWinky-HUD-v1-Lock-"+
        std::to_wstring(pid);
    HANDLE sharedLock=OpenMutexW(SYNCHRONIZE|MUTEX_MODIFY_STATE,
                                FALSE,mutexName.c_str());
    CHECK(sharedLock!=nullptr);
    const std::wstring dataName=L"Local\\SlinkyWinky-HUD-v1-Data-"+
        std::to_wstring(pid);
    HANDLE sharedData=OpenFileMappingW(FILE_MAP_ALL_ACCESS,FALSE,dataName.c_str());
    CHECK(sharedData!=nullptr);
    auto* testWire=static_cast<TestHudWire*>(
        MapViewOfFile(sharedData,FILE_MAP_ALL_ACCESS,0,0,sizeof(TestHudWire)));
    CHECK(testWire!=nullptr);
    // A valid but older v1 frame must not be re-admitted by a reader that
    // has already seen sequence 2. Simulate a stale mapping independently
    // from the protected production publishing API.
    CHECK(WaitForSingleObject(sharedLock,1000)==WAIT_OBJECT_0);
    testWire->fields[9]=1; // prior sequence
    testWire->fields[0]=1; // prior tick
    testWire->fields[7]=1000; // prior source time
    testWire->beat_ms=GetTickCount64();
    CHECK(ReleaseMutex(sharedLock));
    CHECK(!reader.read());
    // An attacker or corrupt writer also cannot edit an accepted sequence.
    CHECK(WaitForSingleObject(sharedLock,1000)==WAIT_OBJECT_0);
    testWire->fields[9]=2;
    testWire->fields[0]=2;
    testWire->fields[7]=1050;
    testWire->fields[4]=123.5; // same sequence, different target distance
    testWire->beat_ms=GetTickCount64();
    CHECK(ReleaseMutex(sharedLock));
    CHECK(!reader.read());
    // Continue with new monotonic frames; no accepted reader state changed.
    std::atomic<DWORD> acquired{WAIT_FAILED};
    auto abandon=[&]() {
        acquired.store(WaitForSingleObject(sharedLock,5000),
                       std::memory_order_relaxed);
        // No ReleaseMutex: the test thread's exit abandons its ownership.
    };
    {
        std::thread owner(abandon);
        owner.join();
    }
    CHECK(acquired.load()==WAIT_OBJECT_0);
    CHECK(!reader.read()); // Fail closed on abandoned/torn wire.
    CHECK(!reader.read()); // The older heartbeat must remain untrusted.
    // The production heartbeat uses GetTickCount64, whose granularity is
    // platform dependent. Two milliseconds is NOT enough on all Windows
    // runners. Observe an actual clock transition, with a bounded timeout,
    // before publishing the replacement after abandonment.
    const ULONGLONG observedTick=GetTickCount64();
    const ULONGLONG tickDeadline=observedTick+2000u;
    while(GetTickCount64()<=observedTick &&
          GetTickCount64()<tickDeadline)
        Sleep(1u);
    CHECK(GetTickCount64()>observedTick);
    status.valid_ticks=3;status.time_ms=1100;
    CHECK(publisher.publish({status,3}));
    view=reader.read();
    CHECK(view && view->sequence==3 && view->status.valid_ticks==3);

    acquired.store(WAIT_FAILED);
    {
        std::thread owner(abandon);
        owner.join();
    }
    CHECK(acquired.load()==WAIT_OBJECT_0);
    status.valid_ticks=4;status.time_ms=1150;
    CHECK(publisher.publish({status,4})); // Publisher recovers full wire.
    view=reader.read();
    CHECK(view && view->sequence==4 && view->status.valid_ticks==4);
    UnmapViewOfFile(testWire);
    CloseHandle(sharedData);
    CloseHandle(sharedLock);
    publisher.revoke();
    CHECK(!reader.read());
    CHECK(!publisher.publish({status,3}));
    reader.close();
    return 0;
} catch(const std::exception& e) {
    // Surface the precise failed CHECK instead of losing it behind a
    // Windows runtime exception code in hosted CTest diagnostics.
    std::cerr<<"WINDOWS_HUD_IPC_TEST_FAILURE: "<<e.what()<<'\n';
    return 6;
}
