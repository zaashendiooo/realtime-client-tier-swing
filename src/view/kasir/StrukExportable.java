package view.kasir;

import java.io.File;
import java.io.IOException;

public interface StrukExportable {
    void exportToFile(File targetFile, String content) throws IOException;
}
