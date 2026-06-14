import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static class Job {

    int jobNumber;
    Process process;
    String commandLine;

    Job(
            int jobNumber,
            Process process,
            String commandLine
    ) {
        this.jobNumber = jobNumber;
        this.process = process;
        this.commandLine = commandLine;
    }
}

private static void reapFinishedJobs() {
    List<Job> completedJobs = new ArrayList<>();
    for (Job job : jobs) {
        if (!job.process.isAlive()) {
            System.out.printf("[%d]+  Done\t\t\t %s%n",
                job.jobNumber, job.commandLine);
            completedJobs.add(job);
        }
    }
    jobs.removeAll(completedJobs);
}
private static final List<Job> jobs =
        new ArrayList<>();

private static int getNextJobNumber() {
    int jobId = 1;
    while (true) {
        final int tempId = jobId;
        if (jobs.stream().noneMatch(j -> j.jobNumber == tempId)) {
            return jobId;
        }
        jobId++;
    }
}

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
private static void createEmptyFile(
        String filename,
        String currentDirectory
) throws Exception {

    File file = new File(filename);

    if (!file.isAbsolute()) {
        file = new File(currentDirectory, filename);
    }

    Files.writeString(file.toPath(), "");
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
reapFinishedJobs();
            System.out.print("$ ");

            String input = scanner.nextLine();

            if (input.isEmpty()) {
                continue;
            }

            
List<String> parts = parseCommand(input);

boolean runInBackground = false;

if (parts.size() > 0 && parts.get(parts.size() - 1).equals("&")) {
    runInBackground = true;
    parts.remove(parts.size() - 1);
}

if (input.contains("|")) {
    try {
        ProcessBuilder pb = new ProcessBuilder("sh", "-c", input);
        pb.inheritIO();
        pb.directory(new File(currentDirectory));
        Process p = pb.start();
        p.waitFor();
    } catch (Exception e) {
        System.out.println("Pipeline error: " + e.getMessage());
    }
    continue;
}

            String stdoutRedirectFile = null;
String stderrRedirectFile = null;

boolean appendStdout = false;
boolean appendStderr = false;

int redirectIndex = -1;
           for (int i = 0; i < parts.size(); i++) {

    String token = parts.get(i);

if (token.equals(">") || token.equals("1>")
        || token.equals(">>")
        || token.equals("1>>")){

        redirectIndex = i;

        if (i + 1 < parts.size()) {
            stdoutRedirectFile = parts.get(i + 1);
            appendStdout =
        token.equals(">>")
        || token.equals("1>>");
        }

        break;
    }

   if (token.equals("2>") || token.equals("2>>")) {

    redirectIndex = i;

    if (i + 1 < parts.size()) {
        stderrRedirectFile = parts.get(i + 1);
        appendStderr = token.equals("2>>");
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
else if (command.equals("jobs")) {

    List<Job> completedJobs = new ArrayList<>();

    for (int i = 0; i < jobs.size(); i++) {

        Job job = jobs.get(i);

        String marker = " ";

        if (i == jobs.size() - 1) {
            marker = "+";
        } else if (i == jobs.size() - 2) {
            marker = "-";
        }

        if (job.process.isAlive()) {

            System.out.printf(
                    "[%d]%s %-24s %s &%n",
                    job.jobNumber,
                    marker,
                    "Running",
                    job.commandLine
            );

        } else {

            System.out.printf(
                    "[%d]%s %-24s %s%n",
                    job.jobNumber,
                    marker,
                    "Done",
                    job.commandLine
            );

            completedJobs.add(job);
        }
    }

    jobs.removeAll(completedJobs);
}
            else if(command.equals("echo")) {

    if (stderrRedirectFile != null) {
        createEmptyFile(
                stderrRedirectFile,
                currentDirectory
        );
    }

    StringBuilder output = new StringBuilder();

                for (int i = 1; i < commandParts.size(); i++) {

                    if (i > 1) {
                        output.append(" ");
                    }

                    output.append(commandParts.get(i));
                }

               if (stdoutRedirectFile != null) {
    File file = new File(stdoutRedirectFile);

    if (!file.isAbsolute()) {
        file = new File(currentDirectory, stdoutRedirectFile);
    }

                   if (appendStdout) {
    Files.writeString(
            file.toPath(),
            output + System.lineSeparator(),
            java.nio.file.StandardOpenOption.CREATE,
            java.nio.file.StandardOpenOption.APPEND
    );
} else {
    Files.writeString(
            file.toPath(),
            output + System.lineSeparator()
    );
}
                } else {
                    System.out.println(output);
                }
            }

            else if (command.equals("pwd")) {

    if (stderrRedirectFile != null) {
        createEmptyFile(
                stderrRedirectFile,
                currentDirectory
        );
    }

               if (stdoutRedirectFile != null) {
    File file = new File(stdoutRedirectFile);

    if (!file.isAbsolute()) {
        file = new File(currentDirectory, stdoutRedirectFile);
    }
if (appendStdout) {
    Files.writeString(
            file.toPath(),
            currentDirectory + System.lineSeparator(),
            java.nio.file.StandardOpenOption.CREATE,
            java.nio.file.StandardOpenOption.APPEND
    );
} else {
    Files.writeString(
            file.toPath(),
            currentDirectory + System.lineSeparator()
    );
}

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

    if (stderrRedirectFile != null) {
        createEmptyFile(
                stderrRedirectFile,
                currentDirectory
        );
    }

                if (commandParts.size() < 2) {
                    continue;
                }

                String target = commandParts.get(1);

                String result;

                if (target.equals("echo")
        || target.equals("exit")
        || target.equals("type")
        || target.equals("pwd")
        || target.equals("cd")
        || target.equals("jobs")) {

                    result = target + " is a shell builtin";

                } else {

                    String executable = findExecutable(target);

                    if (executable != null) {
                        result = target + " is " + executable;
                    } else {
                        result = target + ": not found";
                    }
                }

               if (stdoutRedirectFile != null) {
    File file = new File(stdoutRedirectFile);

    if (!file.isAbsolute()) {
        file = new File(currentDirectory, stdoutRedirectFile);
    }
if (appendStdout) {
    Files.writeString(
            file.toPath(),
            result + System.lineSeparator(),
            java.nio.file.StandardOpenOption.CREATE,
            java.nio.file.StandardOpenOption.APPEND
    );
} else {
    Files.writeString(
            file.toPath(),
            result + System.lineSeparator()
    );
}

                } else {
                    System.out.println(result);
                }
            }

            else {

                String executable = findExecutable(command);

                if (executable != null) {

                    List<String> processArgs = new ArrayList<>();

processArgs.add(command);

for (int i = 1; i < commandParts.size(); i++) {
    processArgs.add(commandParts.get(i));
}

ProcessBuilder pb =
        new ProcessBuilder(processArgs);
        pb.inheritIO();

pb.environment().put(
        "PATH",
        System.getenv("PATH")
);

                    pb.directory(new File(currentDirectory));

                    if (stdoutRedirectFile != null) {

    File file = new File(stdoutRedirectFile);

    if (!file.isAbsolute()) {
        file = new File(
                currentDirectory,
                stdoutRedirectFile
        );
    }

    if (appendStdout) {
        pb.redirectOutput(
                ProcessBuilder.Redirect.appendTo(file)
        );
    } else {
        pb.redirectOutput(file);
    }
}

if (stderrRedirectFile != null) {

    File file = new File(stderrRedirectFile);

    if (!file.isAbsolute()) {
        file = new File(
                currentDirectory,
                stderrRedirectFile
        );
    }

    if (appendStderr) {
        pb.redirectError(
                ProcessBuilder.Redirect.appendTo(file)
        );
    } else {
        pb.redirectError(file);
    }
}

                    Process process = pb.start();

if (runInBackground) {

    String commandLine =
            String.join(" ", commandParts);

    int jobId = getNextJobNumber();
jobs.add(new Job(jobId, process, commandLine));
System.out.println("[" + jobId + "] " + process.pid());

} else {
    process.waitFor();
}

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