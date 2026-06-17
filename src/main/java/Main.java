import java.util.Scanner;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String input = sc.nextLine();
            if (input.isBlank()) {
                continue;
            }

            String[] parts = input.trim().split("\\s+");
            String command = parts[0];

            if (command.equals("exit")) {
                return;
            } else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (command.equals("echo")) {
                System.out.println(input.substring(5));
            } else if (command.equals("type")) {
                String target = input.substring(5);
                if (target.equals("exit") ||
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
                processCommand.add(command);
                processCommand.addAll(Arrays.asList(parts).subList(1, parts.length));

                Process process = new ProcessBuilder(processCommand)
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
}