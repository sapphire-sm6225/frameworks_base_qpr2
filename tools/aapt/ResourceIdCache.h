//
// Copyright 2012 The Android Open Source Project
//
// Manage a resource ID cache.

#ifndef RESOURCE_ID_CACHE_H
#define RESOURCE_ID_CACHE_H

#include <map>
using namespace std;

class android::String16;

class ResourceIdCache {
public:
    ResourceIdCache();
    ~ResourceIdCache();

    uint32_t lookup(const android::String16& package,
            const android::String16& type,
            const android::String16& name,
            bool onlyPublic);

    void store(const android::String16& package,
            const android::String16& type,
            const android::String16& name,
            bool onlyPublic,
            uint32_t resId);

private:
    static const size_t MAX_CACHE_ENTRIES = 1024;

    struct CacheEntry {
        android::String16 package;
        android::String16 type;
        android::String16 name;
        bool onlyPublic;
        uint32_t id;

        CacheEntry() {}
        CacheEntry(const android::String16& p, const android::String16& t,
                const android::String16& n, bool op, uint32_t resId)
                : package(p), type(t), name(n), onlyPublic(op), id(resId) { }
    };

    map< uint32_t, CacheEntry > mIdMap;

    // metrics
    size_t mHits;
    size_t mMisses;
    size_t mCollisions;

public:
    void dump(void);
};

#endif
