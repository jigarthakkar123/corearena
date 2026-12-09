package com.codearena.model.enums;

public enum Language {
    JAVA("Java", "java", "Main.java"),
    PYTHON("Python 3", "python", "main.py"),
    NODEJS("Node.js (JS)", "javascript", "main.js"),
    CPP("C++ 17", "cpp", "main.cpp"),
    CSHARP("C# (.NET)", "csharp", "Program.cs"),
    PHP("PHP 8", "php", "main.php");

    private final String displayName;
    private final String monacoId;
    private final String fileName;

    Language(String displayName, String monacoId, String fileName) {
        this.displayName = displayName;
        this.monacoId = monacoId;
        this.fileName = fileName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getMonacoId() {
        return monacoId;
    }

    public String getFileName() {
        return fileName;
    }
}
