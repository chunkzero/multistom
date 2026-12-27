package net.minestom.server.registry;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Mutable tag definitions and their revision, independent of the registry's entry storage. */
final class RegistryTags<T> {
    private final Map<TagKey<T>, RegistryTag<T>> tags = new ConcurrentHashMap<>();
    private final AtomicLong revision = new AtomicLong();

    @Nullable RegistryTag<T> get(TagKey<T> key) {
        return tags.get(key);
    }

    RegistryTag<T> getOrCreate(TagKey<T> key) {
        return tags.computeIfAbsent(key, tag -> {
            revision.incrementAndGet();
            return new RegistryTagImpl<>(tag, Set.of());
        });
    }

    boolean remove(TagKey<T> key) {
        if (tags.remove(key) == null) return false;
        revision.incrementAndGet();
        return true;
    }

    /** Removes an entry from every tag that lists it. */
    void removeMember(RegistryKey<T> key) {
        tags.replaceAll((tagKey, members) -> {
            if (!members.contains(key)) return members;
            final Set<RegistryKey<T>> remaining = new HashSet<>();
            members.forEach(remaining::add);
            remaining.remove(key);
            return new RegistryTagImpl<>(tagKey, remaining);
        });
        revision.incrementAndGet();
    }

    Collection<RegistryTag<T>> values() {
        return Collections.unmodifiableCollection(tags.values());
    }

    int size() {
        return tags.size();
    }

    long revision() {
        return revision.get();
    }

    void load(Map<TagKey<T>, RegistryTag<T>> source) {
        tags.putAll(source);
        revision.incrementAndGet();
    }

    RegistryTags<T> copy() {
        var copy = new RegistryTags<T>();
        copy.load(tags);
        return copy;
    }
}
