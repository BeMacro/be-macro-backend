package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.infrastructure.config.JGitConfiguration;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReproduceGitCloneTest {

    @TempDir
    Path tempDir;

    @Test
    void testCloneAndBlame() throws Exception {
        // Setup configuration to use temp dir
        JGitConfiguration config = new JGitConfiguration();
        config.setBaseClonePath(tempDir.toString());
        config.setNoCheckout(true); // Using the suspect configuration

        RepositoryCloner cloner = new RepositoryCloner(config);

        String repoUrl = "https://github.com/octocat/Hello-World.git";
        String clonedPath = null;

        try {
            System.out.println("Attempting to clone: " + repoUrl);
            clonedPath = cloner.cloneRepository(repoUrl, null);
            System.out.println("Clone successful at: " + clonedPath);

            // Open the mapped repository
            try (org.eclipse.jgit.lib.Repository repository = new org.eclipse.jgit.storage.file.FileRepositoryBuilder()
                    .setGitDir(new File(clonedPath, ".git"))
                    .build()) {

                // Find a commit (HEAD)
                try (org.eclipse.jgit.api.Git git = new org.eclipse.jgit.api.Git(repository)) {
                    Iterable<org.eclipse.jgit.revwalk.RevCommit> commits = git.log().call();
                    org.eclipse.jgit.revwalk.RevCommit commit = commits.iterator().next();
                    String sha = commit.getName();
                    System.out.println("Analyzing commit: " + sha);

                    // Try to blame "README" (which exists in Hello-World)
                    // Note: In Octocat/Hello-World, the file is "README" (no extension) in early
                    // commits?
                    // Actually checking the tree would be safer, but let's try "README" or
                    // "README.md"

                    // Let's list files to be sure
                    try (org.eclipse.jgit.treewalk.TreeWalk treeWalk = new org.eclipse.jgit.treewalk.TreeWalk(
                            repository)) {
                        treeWalk.addTree(commit.getTree());
                        treeWalk.setRecursive(true);
                        while (treeWalk.next()) {
                            String path = treeWalk.getPathString();
                            System.out.println("Found file: " + path);

                            // Try blame on this file
                            org.eclipse.jgit.api.BlameCommand blame = git.blame()
                                    .setFilePath(path)
                                    .setStartCommit(commit);

                            org.eclipse.jgit.blame.BlameResult result = blame.call();

                            if (result != null) {
                                int lines = result.getResultContents().size();
                                System.out.println("Blame result lines for " + path + ": " + lines);
                                assertTrue(lines > 0, "Blame should return lines for " + path);
                            } else {
                                System.out.println("Blame result is null for " + path);
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        } finally {
            if (clonedPath != null) {
                // cloner.deleteRepository(clonedPath);
            }
        }
    }

}
