#pragma once

#include <atomic>
#include <chrono>
#include <filesystem>
#include <fstream>
#include <mutex>
#include <random>
#include <string>
#include <system_error>
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#endif

namespace slinkywinky::prefs_file_io {

// One established cooperative publication gate for the standalone preview
// owner and explicitly saved/imported .swp preview documents. Reuse the
// historical Windows mutex name so existing profile editor processes keep
// serializing their read/CAS/save/recovery transactions after this move.
// This is NOT a security lock against uncooperative filesystem writers.
struct DocumentWriteGate final {
#ifdef _WIN32
    HANDLE handle=nullptr;
    bool acquired=false;
    DocumentWriteGate() noexcept {
        handle=CreateMutexW(nullptr,FALSE,
            L"Local\\SlinkyWinky-Standalone-Preview-Profile-v1");
        if(handle){
            const auto code=WaitForSingleObject(handle,2000u);
            acquired=(code==WAIT_OBJECT_0 || code==WAIT_ABANDONED);
        }
    }
    ~DocumentWriteGate() noexcept {
        if(acquired)ReleaseMutex(handle);
        if(handle)CloseHandle(handle);
    }
#else
    // The existing non-Windows standalone test scope has process-local
    // ownership only; do not imply cross-process POSIX exclusion here.
    // Reentrant on this thread: the standalone CAS owner already holds
    // the gate when it calls the canonical save_settings() writer.
    // This matches Windows' reentrant named-mutex ownership semantics.
    inline static std::recursive_mutex in_process{};
    std::unique_lock<std::recursive_mutex> guard;
    DocumentWriteGate():guard(in_process){}
    bool acquired=true;
#endif
    DocumentWriteGate(const DocumentWriteGate&)=delete;
    DocumentWriteGate& operator=(const DocumentWriteGate&)=delete;
};


// A bounded read also checks the actual stream length, not a stale file_size.
inline bool read(const std::filesystem::path& path, std::size_t limit,
                 std::string& output) {
    // Do not follow symlinks: readers admit the same regular-file object
    // class as publication. This does not defend hostile parent-directory
    // races, since admission and open are distinct operations.
    std::error_code status_error;
    const auto status = std::filesystem::symlink_status(path, status_error);
    if (status_error || !std::filesystem::is_regular_file(status)) return false;
    std::ifstream input(path, std::ios::binary);
    if (!input) return false;
    std::string contents;
    char buffer[256];
    while (input.read(buffer, sizeof(buffer)) || input.gcount() > 0) {
        const auto count = static_cast<std::size_t>(input.gcount());
        if (count > limit - contents.size()) return false;
        contents.append(buffer, count);
    }
    if (input.bad() || !input.eof()) return false;
    output.swap(contents);
    return true;
}

class ScratchDirectory {
    std::filesystem::path path_;
public:
    ScratchDirectory() = default;
    ScratchDirectory(const ScratchDirectory&) = delete;
    ScratchDirectory& operator=(const ScratchDirectory&) = delete;
    ~ScratchDirectory() noexcept {
        if (path_.empty()) return;
        try {
            std::error_code ignored;
            // Remove only the file and directory we created, never recurse.
            std::filesystem::remove(path_ / "contents", ignored);
            std::filesystem::remove(path_, ignored);
        } catch (...) {}
    }
    bool create(const std::filesystem::path& parent) {
        static std::atomic<unsigned long long> sequence{0};
        std::random_device random;
        for (unsigned attempt = 0; attempt < 32; ++attempt) {
            auto candidate = parent / (".slinkywinky-prefs-" +
                std::to_string(random()) + "-" +
                std::to_string(sequence.fetch_add(1, std::memory_order_relaxed)));
            std::error_code error;
            if (std::filesystem::create_directory(candidate, error)) {
                path_.swap(candidate);
                return true;
            }
            if (error && error != std::errc::file_exists) return false;
        }
        return false;
    }
    std::filesystem::path file() const { return path_ / "contents"; }
};

// Same-filesystem replacement. A failed write/close/rename leaves the
// existing destination in place. No crash-durability or hostile-directory
// guarantee; the destination directory must be trusted by the caller.
inline bool publish(const std::filesystem::path& path,
                    const std::string& contents,bool overwrite,
                    bool allow_empty_archive=false) {
    // Ordinary settings publications always require a nonempty document.
    // Exact-byte damaged-file archives may legitimately contain zero bytes,
    // but must use exclusive create-new, never replacement.
    if (path.empty() || (contents.empty() &&
        (!allow_empty_archive || overwrite))) return false;
    const auto parent = path.parent_path().empty()
        ? std::filesystem::path(".") : path.parent_path();
    std::error_code directory_error;
    std::filesystem::create_directories(parent, directory_error);
    if (directory_error) return false;
    // Do not silently replace a symlink, FIFO, device, socket or directory.
    // Atomic create-new still handles a concurrent regular-file creator.
    std::error_code destination_error;
    const auto destination = std::filesystem::symlink_status(path, destination_error);
    if (destination_error &&
        destination_error != std::errc::no_such_file_or_directory) return false;
    if (!destination_error &&
        destination.type() != std::filesystem::file_type::not_found &&
        (!overwrite || !std::filesystem::is_regular_file(destination))) return false;
    ScratchDirectory scratch;
    if (!scratch.create(parent)) return false;
    const auto temp = scratch.file();
    {
        std::ofstream output(temp, std::ios::binary | std::ios::trunc);
        if (!output) return false;
        output.write(contents.data(), static_cast<std::streamsize>(contents.size()));
        output.flush();
        if (!output) return false;
        output.close();
        if (!output) return false;
    }
#ifdef _WIN32
    const DWORD flags=MOVEFILE_WRITE_THROUGH |
        (overwrite?MOVEFILE_REPLACE_EXISTING:0);
    return MoveFileExW(temp.c_str(), path.c_str(), flags) != 0;
#else
    if(overwrite) {
        std::error_code error;
        std::filesystem::rename(temp, path, error);
        return !error;
    }
    // A hard link publishes the already closed file atomically and fails
    // if the destination exists. The scratch owner removes its own link.
    // On filesystems without hard-link support, fail closed; never fall
    // back to a check-then-overwrite sequence.
    std::error_code error;
    std::filesystem::create_hard_link(temp,path,error);
    return !error;
#endif
}
inline bool replace(const std::filesystem::path& path,
                    const std::string& contents) {
    return publish(path,contents,true);
}
inline bool create_new(const std::filesystem::path& path,
                       const std::string& contents) {
    return publish(path,contents,false);
}
// Recovery-only: an empty malformed original still needs an exact-byte
// immutable copy. This does not relax ordinary settings publication.
inline bool create_new_exact_archive(const std::filesystem::path& path,
                                     const std::string& contents) {
    return publish(path,contents,false,true);
}

} // namespace slinkywinky::prefs_file_io
