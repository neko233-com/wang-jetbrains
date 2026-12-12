package com.neko233.wang;

import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.ScrollType;
import com.intellij.openapi.ui.Messages;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FormatAction extends AnAction {
    public static final class Definition extends FormatAction {}
    public static final class Usages extends FormatAction {}
    public static final class Rename extends FormatAction {}
    @Override
    public ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    private static boolean available(AnActionEvent event) {
        var file = event.getData(CommonDataKeys.VIRTUAL_FILE);
        var editor = event.getData(CommonDataKeys.EDITOR);
        return event.getProject() != null && file != null && "wang".equals(file.getExtension())
            && editor != null && !editor.isViewer() && editor.getDocument().isWritable();
    }

    @Override
    public void update(AnActionEvent event) {
        event.getPresentation().setEnabledAndVisible(available(event));
    }

    private static Path executable() throws IOException {
        var override = System.getenv("WANG_CLI");
        if (override != null && !override.isBlank()) return Path.of(override);
        var name = File.separatorChar == '\\' ? "wang.exe" : "wang";
        for (String dir : System.getenv().getOrDefault("PATH", "").split(File.pathSeparator)) {
            var file = Path.of(dir).resolve(name);
            if (file.isAbsolute() && Files.isRegularFile(file) && Files.isExecutable(file)) return file;
        }
        throw new IOException("Add wang to PATH or set WANG_CLI to its absolute path.");
    }

    @Override
    public void actionPerformed(AnActionEvent event) {
        if (!available(event)) return;
        var project = event.getProject();
        var editor = event.getData(CommonDataKeys.EDITOR);
        if (editor == null || project == null) return;
        var document = editor.getDocument();
        var stamp = document.getModificationStamp();
        var input = document.getText();
        int at = editor.getCaretModel().getOffset();
        String rename = this instanceof Rename
            ? Messages.showInputDialog(project, "New local name:", "Wang Rename", null) : null;
        if (this instanceof Rename && (rename == null || rename.isBlank())) return;
        var app = ApplicationManager.getApplication();
        app.executeOnPooledThread(() -> {
            try {
                if (this instanceof Definition || this instanceof Usages || this instanceof Rename) {
                    var symbol = WangFormat.query(executable(), input, at, rename);
                    app.invokeLater(() -> {
                        if (project.isDisposed() || editor.isDisposed() || stamp != document.getModificationStamp()) return;
                        var offsets = symbol.offsets();
                        int length = symbol.name().length();
                        if (rename != null) {
                            if (!document.isWritable()) return;
                            WriteCommandAction.runWriteCommandAction(project, "Rename Wang Local", null, () -> {
                                java.util.Arrays.sort(offsets);
                                for (int i = offsets.length - 1; i >= 0; i--)
                                    document.replaceString(offsets[i], offsets[i] + length, rename);
                            });
                            return;
                        }
                        int chosen = 0;
                        if (this instanceof Usages) {
                            var items = java.util.Arrays.stream(offsets).mapToObj(p -> {
                                int line = document.getLineNumber(p);
                                return (line + 1) + ":" + (p - document.getLineStartOffset(line) + 1) + "  " +
                                    input.substring(document.getLineStartOffset(line), document.getLineEndOffset(line)).strip();
                            }).toArray(String[]::new);
                            chosen = Messages.showChooseDialog(project, "Declaration and references in this file",
                                symbol.name(), null, items, items[0]);
                        }
                        if (chosen < 0 || editor.isDisposed() || stamp != document.getModificationStamp()) return;
                        editor.getCaretModel().moveToOffset(offsets[chosen]);
                        editor.getSelectionModel().setSelection(offsets[chosen], offsets[chosen] + length);
                        editor.getScrollingModel().scrollToCaret(ScrollType.CENTER);
                    });
                    return;
                }
                var output = WangFormat.run(executable(), input);
                if (output.equals(input)) return;
                app.invokeLater(() -> {
                    if (project.isDisposed() || editor.isDisposed() || !document.isWritable()) return;
                    WriteCommandAction.runWriteCommandAction(project, "Format Wang File", null, () -> {
                        if (document.getModificationStamp() == stamp) document.setText(output);
                    });
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException | IllegalArgumentException e) {
                app.invokeLater(() -> {
                    if (!project.isDisposed()) Messages.showErrorDialog(project, e.getMessage(), "Wang");
                });
            }
        });
    }
}
