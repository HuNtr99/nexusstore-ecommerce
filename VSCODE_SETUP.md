# Run NexusStore in VS Code

## 1. Install

1. [JDK 11 or newer](https://adoptium.net). In the installer, turn on **Add to PATH** and **Set JAVA_HOME**.
2. [VS Code](https://code.visualstudio.com).
3. The **Extension Pack for Java** by Microsoft, from the Extensions panel.

Check the installation in a terminal. Both commands must show the same version:

```bash
java -version
javac -version
```

## 2. Open the project

Choose **File → Open Folder** and select the `nexusstore-ecommerce` folder.

## 3. Start the server

Use one of these:

- **Terminal:** run `./run.sh` on macOS or Linux, or `run.bat` on Windows.
- **Build task:** press `Ctrl+Shift+B`, or `Cmd+Shift+B` on a Mac. This runs the **3. Run Server** task.
- **Debugger:** press `F5`. You can then use breakpoints.

Open <http://localhost:8080> when the terminal shows `Ecommerce Server started on port 8080`. The demo accounts are in the [README](README.md#demo-accounts).

## Problems

| Problem | Solution |
| :--- | :--- |
| `javac not found` | Install a JDK, not only a JRE, and restart the terminal |
| `Address already in use` | Another program uses port 8080. Stop it first |
| The page is blank or old | Start the server with the run script, then reload with `Ctrl+Shift+R` |
