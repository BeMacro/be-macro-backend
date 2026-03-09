import os

widget_dir = "src/main/java/com/bemacro/git/application/service/widget"
commit_key_import = "import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;\n"
pr_key_import = "import com.bemacro.git.domain.valueobject.constants.PrColumnKey;\n"

for root, _, files in os.walk(widget_dir):
    for f in files:
        if f.endswith(".java"):
            path = os.path.join(root, f)
            with open(path, "r") as file:
                content = file.read()
            
            modified = False
            
            if "CommitColumnKey." in content and commit_key_import not in content:
                # Add import right after the first import statement
                content = content.replace("import ", commit_key_import + "import ", 1)
                modified = True
                
            if "PrColumnKey." in content and pr_key_import not in content:
                content = content.replace("import ", pr_key_import + "import ", 1)
                modified = True
                
            if modified:
                with open(path, "w") as file:
                    file.write(content)
                print(f"Added imports to {path}")
