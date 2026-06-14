import java.io.File;
import java.nio.file.Files;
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

            String redirectFile = null;
            int redirectIndex = -1;

            for (int i = 0; i < parts.size(); i++) {

                if (parts.get(i).equals(">") ||
                        parts.get(i).equals("1>")) {

                    redirectIndex = i;

                    if (i + 1 < parts.size()) {
                        redirectFile = parts.get(i + 1);
                    }

                    break;
                }
            }

            List<String> commandParts;

            if (redirectIndex != -1) {
                commandParts =
                        new ArrayList<>(parts.subList(0, redirectIndex));
            } else {
                commandParts = parts;
            }

            if (commandParts.isEmpty()) {
                continue;
            }

            String command = commandParts.get(0);

            if (command.equals("exit")) {
                break;
            }

            else if (command.equals("echo")) {

                StringBuilder output = new StringBuilder();

                for (int i = 1; i < commandParts.size(); i++) {

                    if (i > 1) {
                        output.append(" ");
                    }

                    output.append(commandParts.get(i));
                }

                if (redirectFile != null) {

                    File file = new File(redirectFile);

                    if (!file.isAbsolute()) {
                        file = new File(currentDirectory, redirectFile);
                    }

                    Files.writeString(
                            file.toPath(),
                            output + System.lineSeparator()
                    );

                } else {
                    System.out.println(output);
                }
            }

            else if (command.equals("pwd")) {

                if (redirectFile != null) {

                    File file = new File(redirectFile);

                    if (!file.isAbsolute()) {
                        file = new File(currentDirectory, redirectFile);
                    }

                    Files.writeString(
                            file.toPath(),
                            currentDirectory + System.lineSeparator()
                    );

                } else {
                    System.out.println(currentDirectory);
                }
            }

            else if (command.equals("cd")) {

                if (commandParts.size() < 2) {
                    continue;
                }

                String path = commandParts.get(1);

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
                                "cd: " + commandParts.get(1)
                                        + ": No such file or directory"
                        );
                    }

                } catch (Exception e) {

                    System.out.println(
                            "cd: " + commandParts.get(1)
                                    + ": No such file or directory"
                    );
                }
            }

            else if (command.equals("type")) {

                if (commandParts.size() < 2) {
                    continue;
                }

                String target = commandParts.get(1);

                String result;

                if (target.equals("echo")
                        || target.equals("exit")
                        || target.equals("type")
                        || target.equals("pwd")
                        || target.equals("cd")) {

                    result = target + " is a shell builtin";

                } else {

                    String executable = findExecutable(target);

                    if (executable != null) {
                        result = target + " is " + executable;
                    } else {
                        result = target + ": not found";
                    }
                }

                if (redirectFile != null) {

                    File file = new File(redirectFile);

                    if (!file.isAbsolute()) {
                        file = new File(currentDirectory, redirectFile);
                    }

                    Files.writeString(
                            file.toPath(),
                            result + System.lineSeparator()
                    );

                } else {
                    System.out.println(result);
                }
            }

            else {

                String executable = findExecutable(command);

                if (executable != null) {

                    List<String> processArgs = new ArrayList<>();
                    processArgs.add(executable);

                    for (int i = 1; i < commandParts.size(); i++) {
                        processArgs.add(commandParts.get(i));
                    }

                    ProcessBuilder pb =
                            new ProcessBuilder(processArgs);

                    pb.directory(new File(currentDirectory));

                    if (redirectFile != null) {

                        File file = new File(redirectFile);

                        if (!file.isAbsolute()) {
                            file = new File(
                                    currentDirectory,
                                    redirectFile
                            );
                        }

                        pb.redirectOutput(file);
                    }

                    Process process = pb.start();

                    if (redirectFile == null) {
                        process.getInputStream()
                                .transferTo(System.out);
                    }

                    process.getErrorStream()
                            .transferTo(System.err);

                    process.waitFor();

                } else {

                    System.out.println(
                            command + ": command not found"
                    );
                }
            }
        }

        scanner.close();
    }
}