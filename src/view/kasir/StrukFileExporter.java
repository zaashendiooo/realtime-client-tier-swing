package view.kasir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Objects;

public class StrukFileExporter implements StrukExportable {
    @Override
    public void exportToFile(File targetFile, String content) throws IOException {
        Objects.requireNonNull(targetFile, "targetFile tidak boleh null");
        Files.writeString(targetFile.toPath(), content != null ? content : "", StandardCharsets.UTF_8);
    }
}
