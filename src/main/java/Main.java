import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static String findExecutable(String command) {
        String pathEnv = System.getenv("PATH");

        if (pathEnv == null) {
            return null;
        }

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String dir : paths) {
            File file = new File(dir, command);

            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }

        return null;
    }

    private static List<String> parseCommand(String input) {

        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {

            char c = input.charAt(i);

            // Backslash inside double quotes
            if (c == '\\' && inDoubleQuotes) {

                if (i + 1 < input.length()) {

                    char next = input.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                    } else {
                        current.append('\\');
                        current.append(next);
                        i++;
                    }
                } else {
                    current.append('\\');
                }

                continue;
            }

            // Backslash outside quotes
            if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {

                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                }

                continue;
            }

            if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                continue;
            }

            if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                continue;
            }

            if (Character.isWhitespace(c)
                    && !inSingleQuotes
                    && !inDoubleQuotes) {

                if (current.length() > 0) {
                    args.add(current.toString());
                    current.setLength(0);
                }

                continue;
            }

            current.append(c);
        }

        if (current.length() > 0) {
            args.add(current.toString());
        }

        return args;
    }

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

        String currentDirectory =
                new File(System.getProperty("user.dir"))
                        .getCanonicalPath();

        while (true) {

            System.out.print("$ ");

            String input = scanner.nextLine();

            if (input.isEmpty()) {
                continue;
            }

            List<String> parts = parseCommand(input);

            if (parts.isEmpty()) {
                continue;
            }

            String command = parts.get(0);

            if (command.equals("exit")) {
                break;
            }

            else if (command.equals("echo")) {

                StringBuilder output = new StringBuilder();

                for (int i = 1; i < parts.size(); i++) {
                    if (i > 1) {
                        output.append(" ");
                    }
                    output.append(parts.get(i));
                }

                System.out.println(output);
            }

            else if (command.equals("pwd")) {
                System.out.println(currentDirectory);
            }

            else if (command.equals("cd")) {

                if (parts.size() < 2) {
                    continue;
                }

                String path = parts.get(1);

                if (path.equals("~")) {
                    path = System.getenv("HOME");
                }

                File dir;

                if (new File(path).isAbsolute()) {
                    dir = new File(path);
                } else {
                    dir = new File(currentDirectory, path);
                }

                try {

                    dir = dir.getCanonicalFile();

                    if (dir.exists() && dir.isDirectory()) {
                        currentDirectory = dir.getAbsolutePath();
                    } else {
                        System.out.println(
                                "cd: " + parts.get(1)
                                        + ": No such file or directory"
                        );
                    }

                } catch (Exception e) {
                    System.out.println(
                            "cd: " + parts.get(1)
                                    + ": No such file or directory"
                    );
                }
            }

            else if (command.equals("type")) {

                if (parts.size() < 2) {
                    continue;
                }

                String target = parts.get(1);

                if (target.equals("echo")
                        || target.equals("exit")
                        || target.equals("type")
                        || target.equals("pwd")
                        || target.equals("cd")) {

                    System.out.println(target + " is a shell builtin");
                } else {

                    String executable = findExecutable(target);

                    if (executable != null) {
                        System.out.println(target + " is " + executable);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }
            }

            else {

                String executable = findExecutable(command);

                if (executable != null) {

                    ProcessBuilder pb = new ProcessBuilder(parts);

                    pb.directory(new File(currentDirectory));

                    Process process = pb.start();

                    process.getInputStream().transferTo(System.out);
                    process.getErrorStream().transferTo(System.err);

                    process.waitFor();

                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }

        scanner.close();
    }
}