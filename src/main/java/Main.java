import java.util.Scanner;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        Path currentDirectory = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();

        while (true) {
            System.out.print("$ ");
            String input = sc.nextLine();
            if (input.isBlank()) {
                continue;
            }

            List<String> parts = parseCommandLine(input);
            if (parts.isEmpty()) {
                continue;
            }
            String command = parts.get(0);

            if (command.equals("exit")) {
                return;
            } else if (command.equals("pwd")) {
                System.out.println(currentDirectory);
            } else if (command.equals("cd")) {
                String target = parts.size() > 1 ? parts.get(1) : "";

                if (target.equals("~")) {
                    String home = System.getenv("HOME");
                    if (home == null || home.isBlank() || !Files.isDirectory(Path.of(home))) {
                        System.out.println("cd: " + target + ": No such file or directory");
                        continue;
                    }
                    currentDirectory = Path.of(home).toAbsolutePath().normalize();
                    continue;
                }

                Path targetPath = Path.of(target);
                Path resolvedPath;

                if (targetPath.isAbsolute()) {
                    resolvedPath = targetPath.toAbsolutePath().normalize();
                } else {
                    // Resolve relative paths (./, ../, and plain subdir names) from the shell's current directory.
                    resolvedPath = currentDirectory.resolve(targetPath).normalize();
                }

                if (Files.isDirectory(resolvedPath)) {
                    currentDirectory = resolvedPath.normalize();
                } else {
                    System.out.println("cd: " + target + ": No such file or directory");
                }
            } else if (command.equals("echo")) {
                StringJoiner output = new StringJoiner(" ");
                for (int i = 1; i < parts.size(); i++) {
                    output.add(parts.get(i));
                }
                System.out.println(output);
            } else if (command.equals("type")) {
                String target = parts.size() > 1 ? parts.get(1) : "";
                if (target.equals("exit") ||
                    target.equals("cd") ||
                    target.equals("pwd") ||
                    target.equals("echo") ||
                    target.equals("type")) {

                    System.out.println(target + " is a shell builtin");
                } else {
                    Path executable = findExecutable(target);

                    if (executable != null) {
                        System.out.println(target + " is " + executable);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }
            } else {
                Path executable = findExecutable(command);
                if (executable == null) {
                    System.out.println(input + ": command not found");
                    continue;
                }

                List<String> processCommand = new ArrayList<>();
                processCommand.addAll(parts);

                Process process = new ProcessBuilder(processCommand)
                        .directory(currentDirectory.toFile())
                        .inheritIO()
                        .start();
                process.waitFor();
            }
        }
    }

    private static Path findExecutable(String name) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isEmpty()) {
            return null;
        }

        for (String dir : pathEnv.split(File.pathSeparator)) {
            Path path = Path.of(dir, name);
            if (Files.exists(path) && Files.isExecutable(path)) {
                return path;
            }
        }

        return null;
    }

    private static List<String> parseCommandLine(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean tokenStarted = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\\' && inDoubleQuote) {
                if (i + 1 < input.length()) {
                    char next = input.charAt(i + 1);
                    if (next == '"' || next == '\\') {
                        current.append(next);
                        tokenStarted = true;
                        i++;
                        continue;
                    }
                    // In double quotes, backslash only escapes specific chars for this stage.
                    current.append('\\');
                    current.append(next);
                    tokenStarted = true;
                    i++;
                    continue;
                }
                current.append('\\');
                tokenStarted = true;
                continue;
            }

            if (c == '\\' && !inSingleQuote && !inDoubleQuote) {
                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    tokenStarted = true;
                    i++;
                } else {
                    current.append('\\');
                    tokenStarted = true;
                }
                continue;
            }

            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                tokenStarted = true;
                continue;
            }

            if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                tokenStarted = true;
                continue;
            }

            if (Character.isWhitespace(c) && !inSingleQuote && !inDoubleQuote) {
                if (tokenStarted) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    tokenStarted = false;
                }
                continue;
            }

            current.append(c);
            tokenStarted = true;
        }

        if (tokenStarted) {
            tokens.add(current.toString());
        }

        return tokens;
    }
}