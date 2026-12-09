package com.codearena.judge;

import com.codearena.model.enums.Language;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
public class LanguageRuntimeRegistry {

    private final boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
    private final Map<Language, Boolean> availabilityCache = new EnumMap<>(Language.class);

    public boolean isAvailable(Language language) {
        Boolean cached = availabilityCache.get(language);
        if (Boolean.TRUE.equals(cached)) {
            return true;
        }
        boolean available = probeRuntime(language);
        if (available) {
            availabilityCache.put(language, true);
        }
        return available;
    }

    public void refreshAvailability() {
        availabilityCache.clear();
        for (Language lang : Language.values()) {
            availabilityCache.put(lang, probeRuntime(lang));
        }
    }

    public String getVersionHint(Language language) {
        return switch (language) {
            case JAVA -> "JDK 21+";
            case PYTHON -> "Python 3.x";
            case NODEJS -> "Node.js 20+";
            case CPP -> "g++ (C++17)";
            case CSHARP -> ".NET SDK 8+";
            case PHP -> "PHP 8.x";
        };
    }

    public List<String> buildCompileCommand(Language language, Path workDir) {
        return switch (language) {
            case JAVA -> List.of("javac", Language.JAVA.getFileName());
            case CPP -> List.of("g++", "-O2", "-std=c++17", Language.CPP.getFileName(), "-o", isWindows ? "main.exe" : "main");
            case CSHARP -> List.of("dotnet", "build", "App.csproj", "-c", "Release", "-o", "out", "--nologo", "-v", "q");
            case PYTHON, NODEJS, PHP -> List.of();
        };
    }

    public List<String> buildRunCommand(Language language, Path workDir, int memoryLimitMb) {
        return switch (language) {
            case JAVA -> List.of("java", "-Xmx" + memoryLimitMb + "m", "Main");
            case PYTHON -> List.of(resolvePythonExecutable(), Language.PYTHON.getFileName());
            case NODEJS -> List.of("node", Language.NODEJS.getFileName());
            case CPP -> List.of(workDir.resolve(isWindows ? "main.exe" : "main").toAbsolutePath().toString());
            case CSHARP -> List.of("dotnet", workDir.resolve("out").resolve("App.dll").toAbsolutePath().toString());
            case PHP -> List.of("php", Language.PHP.getFileName());
        };
    }

    public void prepareWorkspace(Language language, Path workDir, String sourceCode) throws IOException {
        Files.writeString(workDir.resolve(language.getFileName()), sourceCode);
        if (language == Language.CSHARP) {
            String csproj = """
                    <Project Sdk="Microsoft.NET.Sdk">
                      <PropertyGroup>
                        <OutputType>Exe</OutputType>
                        <TargetFramework>net8.0</TargetFramework>
                        <ImplicitUsings>enable</ImplicitUsings>
                        <Nullable>enable</Nullable>
                      </PropertyGroup>
                    </Project>
                    """;
            Files.writeString(workDir.resolve("App.csproj"), csproj);
        }
    }

    private String resolvePythonExecutable() {
        if (canExecute("python3", "--version")) {
            return "python3";
        }
        return "python";
    }

    private boolean probeRuntime(Language language) {
        return switch (language) {
            case JAVA -> canExecute("javac", "-version") && canExecute("java", "-version");
            case PYTHON -> canExecute("python3", "--version") || canExecute("python", "--version");
            case NODEJS -> canExecute("node", "-v");
            case CPP -> canExecute("g++", "--version");
            case CSHARP -> canExecute("dotnet", "--version");
            case PHP -> canExecute("php", "-v");
        };
    }

    private boolean canExecute(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            boolean finished = p.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                return false;
            }
            return p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
