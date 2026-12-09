import java.nio.file.*;
import com.googlecode.d2j.dex.Dex2jar;
import com.googlecode.d2j.reader.MultiDexFileReader;
import com.googlecode.dex2jar.tools.BaksmaliBaseDexExceptionHandler;

public class ConvertApk {
    public static void main(String[] args) throws Exception {
        Path output = Path.of(args[1]);
        Files.createDirectories(output.getParent());
        Files.deleteIfExists(output);
        var handler = new BaksmaliBaseDexExceptionHandler();
        Dex2jar.from(MultiDexFileReader.open(Files.readAllBytes(Path.of(args[0]))))
            .withExceptionHandler(handler).reUseReg(false).topoLogicalSort().skipDebug(true)
            .optimizeSynchronized(false).printIR(false).noCode(false).skipExceptions(false)
            .dontSanitizeNames(true).computeFrames(true).to(output);
        if (handler.hasException()) throw new AssertionError("DEX conversion failed");
    }
}
