import java.lang.reflect.*;
import java.util.*;
import java.util.jar.*;
import org.objectweb.asm.ClassReader;
import kotlinx.serialization.KSerializer;
import kotlinx.serialization.internal.GeneratedSerializer;
import kotlinx.serialization.internal.StringSerializer;
import kotlinx.serialization.json.Json;

public class VerifySerializers {
    public static void main(String[] args) throws Exception {
        int checked = 0;
        try (JarFile jar = new JarFile(args[0])) {
            for (JarEntry entry : Collections.list(jar.entries())) {
                if (!entry.getName().endsWith(".class")) continue;
                ClassReader reader = new ClassReader(jar.getInputStream(entry));
                if (!Arrays.asList(reader.getInterfaces()).contains("kotlinx/serialization/internal/GeneratedSerializer")) continue;
                String name = reader.getClassName().replace('/', '.');
                Class<?> cls = Class.forName(name, false, VerifySerializers.class.getClassLoader());
                if (!GeneratedSerializer.class.isAssignableFrom(cls) || cls.isInterface() || Modifier.isAbstract(cls.getModifiers())) continue;
                GeneratedSerializer<?> serializer;
                try {
                    Field instance = Arrays.stream(cls.getDeclaredFields())
                        .filter(f -> Modifier.isStatic(f.getModifiers()) && f.getType() == cls)
                        .findFirst().orElseThrow(NoSuchFieldException::new);
                    instance.setAccessible(true);
                    serializer = (GeneratedSerializer<?>) instance.get(null);
                } catch (NoSuchFieldException e) {
                    Constructor<?> constructor = Arrays.stream(cls.getDeclaredConstructors())
                        .filter(c -> Arrays.stream(c.getParameterTypes()).allMatch(KSerializer.class::isAssignableFrom))
                        .max(Comparator.comparingInt(Constructor::getParameterCount)).orElseThrow();
                    constructor.setAccessible(true);
                    Object[] params = new Object[constructor.getParameterCount()];
                    Arrays.fill(params, StringSerializer.INSTANCE);
                    serializer = (GeneratedSerializer<?>) constructor.newInstance(params);
                }
                serializer.typeParametersSerializers();
                serializer.childSerializers();
                serializer.getDescriptor().hashCode();
                if (serializer.getDescriptor().getSerialName().endsWith("LibraryDto")) {
                    checkLibraryJson(serializer);
                }
                checked++;
            }
        }
        if (checked == 0) throw new AssertionError("No generated serializers found");
        System.out.println("Verified " + checked + " converted serializers");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void checkLibraryJson(KSerializer serializer) {
        String fixture = "{\"id\":\"library-1\",\"name\":\"Local library\"}";
        Object library = Json.Default.decodeFromString(serializer, fixture);
        if (!fixture.equals(Json.Default.encodeToString(serializer, library))) {
            throw new AssertionError("Library JSON round trip failed");
        }
        System.out.println("Library JSON round trip passed");
    }
}
