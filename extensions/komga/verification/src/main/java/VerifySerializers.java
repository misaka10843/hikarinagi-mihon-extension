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
                checkDtoJson(serializer);
                checked++;
            }
        }
        if (checked == 0) throw new AssertionError("No generated serializers found");
        System.out.println("Verified " + checked + " converted serializers");
    }

    private static <T> void checkLibraryJson(KSerializer<T> serializer) {
        String fixture = "{\"id\":\"library-1\",\"name\":\"Local library\"}";
        T library = Json.Default.decodeFromString(serializer, fixture);
        if (!fixture.equals(Json.Default.encodeToString(serializer, library))) {
            throw new AssertionError("Library JSON round trip failed");
        }
        System.out.println("Library JSON round trip passed");
    }

    private static <T> void checkDtoJson(KSerializer<T> serializer) {
        String name = serializer.getDescriptor().getSerialName();
        String fixture = switch (name.substring(name.lastIndexOf('.') + 1)) {
            case "PageWrapperDto" -> """
                {"content":["sample"],"last":true}
                """;
            case "SeriesDto" -> """
                {"id":"series-1","booksCount":1,
                 "metadata":{"status":"ENDED","title":"Sample","summary":"","genres":[],"tags":[]},
                 "booksMetadata":{"summary":""}}
                """;
            case "BookDto" -> """
                {"id":"book-1","seriesTitle":"Sample","created":null,
                 "fileLastModified":"2026-12-09T00:00:00Z","sizeBytes":1024,"size":"1 KB","media":{},
                 "metadata":{"title":"Chapter","summary":"","number":"1","numberSort":1,
                             "releaseDate":null,"authors":[],"tags":[]}}
                """;
            case "ReadListDto" -> "{\"id\":\"list-1\",\"name\":\"Sample\",\"summary\":\"\"}";
            default -> null;
        };
        if (fixture == null) return;
        T value = Json.Default.decodeFromString(serializer, fixture);
        Json.Default.decodeFromString(serializer, Json.Default.encodeToString(serializer, value));
        System.out.println("DTO JSON decode passed: " + name);
    }
}
