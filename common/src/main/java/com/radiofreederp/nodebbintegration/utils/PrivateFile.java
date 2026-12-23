package com.radiofreederp.nodebbintegration.utils;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.EnumSet;
import java.util.Set;

/** Keeps other users of the machine out of a file that holds a secret. */
public final class PrivateFile {
    private PrivateFile() {}

    private static final Set<PosixFilePermission> OWNER = PosixFilePermissions.fromString("rw-------");
    private static final Set<PosixFilePermission> OTHERS = PosixFilePermissions.fromString("------rwx");

    /**
     * Call before writing the file. A missing file is created empty for its
     * owner only, so that it is never readable by others. An existing one
     * only loses the permissions of others: a hosting panel may read it
     * through its group. Does nothing where that isn't supported, as on Windows.
     */
    public static void prepare(Path file) {
        try {
            try {
                Files.createFile(file, PosixFilePermissions.asFileAttribute(OWNER));
            } catch (FileAlreadyExistsException e) {
                Set<PosixFilePermission> permissions = EnumSet.noneOf(PosixFilePermission.class);
                permissions.addAll(Files.getPosixFilePermissions(file));
                if (permissions.removeAll(OTHERS)) Files.setPosixFilePermissions(file, permissions);
            }
        } catch (IOException | UnsupportedOperationException | SecurityException ignored) {
            // The settings are still saved, with the permissions the system gives them.
        }
    }
}
