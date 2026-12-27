package io.github.trysac.spring_config_docs;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Command line entry point: {@code spring-config-docs <metadata> --markdown f --schema f}. */
public final class Cli {
  private static final String USAGE =
      "usage: spring-config-docs <metadata> [--markdown FILE] [--schema FILE] [--check]";
  private static final int MAX_ARG = 100;

  private Cli() {}

  private record Target(String path, String content) {}

  /**
   * Runs the tool and exits with a non-zero status on failure.
   *
   * @param args the command line arguments
   */
  public static void main(String[] args) {
    int code = run(args, System.out, System.err);
    if (code != 0) {
      System.exit(code);
    }
  }

  /**
   * Runs the tool.
   *
   * @param args the command line arguments
   * @param out the stream for progress messages
   * @param err the stream for errors
   * @return 0 on success, 1 when {@code --check} finds a stale file, 2 on usage or input errors
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    String input = null;
    String markdown = null;
    String schema = null;
    boolean check = false;
    int i = 0;
    while (i < args.length) {
      String arg = args[i];
      if (arg.equals("--check")) {
        check = true;
      } else if (arg.equals("--markdown") || arg.equals("--schema")) {
        i++;
        if (i >= args.length) {
          return usage(err, arg + " needs a file name");
        }
        if (arg.equals("--markdown")) {
          markdown = args[i];
        } else {
          schema = args[i];
        }
      } else if (arg.startsWith("--") || input != null) {
        return usage(err, "unexpected argument: " + abbreviate(arg));
      } else {
        input = arg;
      }
      i++;
    }
    if (input == null) {
      return usage(err, "missing metadata file");
    }
    if (markdown == null && schema == null) {
      return usage(err, "give --markdown and/or --schema");
    }
    Metadata metadata;
    try {
      metadata = MetadataReader.read(Path.of(input));
    } catch (MetadataException | InvalidPathException e) {
      err.println("spring-config-docs: " + abbreviate(String.valueOf(e.getMessage())));
      return 2;
    }
    List<Target> targets = new ArrayList<>();
    if (markdown != null) {
      targets.add(new Target(markdown, MarkdownWriter.write(metadata)));
    }
    if (schema != null) {
      targets.add(new Target(schema, JsonSchemaWriter.write(metadata)));
    }
    return check ? check(targets, err) : write(targets, out, err);
  }

  private static int check(List<Target> targets, PrintStream err) {
    int code = 0;
    for (Target t : targets) {
      if (!upToDate(t)) {
        err.println(abbreviate(t.path()) + " is out of date");
        code = 1;
      }
    }
    return code;
  }

  private static boolean upToDate(Target t) {
    try {
      byte[] current = Files.readAllBytes(Path.of(t.path()));
      return Arrays.equals(current, t.content().getBytes(StandardCharsets.UTF_8));
    } catch (IOException | InvalidPathException e) {
      return false;
    }
  }

  private static int write(List<Target> targets, PrintStream out, PrintStream err) {
    for (Target t : targets) {
      try {
        Path path = Path.of(t.path());
        Path parent = path.getParent();
        if (parent != null) {
          Files.createDirectories(parent);
        }
        Files.writeString(path, t.content(), StandardCharsets.UTF_8);
        out.println("wrote " + abbreviate(t.path()));
      } catch (IOException | InvalidPathException e) {
        err.println("spring-config-docs: cannot write " + abbreviate(t.path()));
        return 2;
      }
    }
    return 0;
  }

  private static int usage(PrintStream err, String problem) {
    err.println("spring-config-docs: " + problem);
    err.println(USAGE);
    return 2;
  }

  private static String abbreviate(String s) {
    return s.length() > MAX_ARG ? s.substring(0, MAX_ARG) : s;
  }
}
