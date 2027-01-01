# Token efficiency
- Grep before reading; read files with offset and limit, never whole when a section is enough.
- Do not repeat research, tool calls or checks of unchanged files. Batch independent operations.
- Edit existing code rather than rewriting files. Reuse components, keep the architecture and earlier decisions.
- Keep output short. No unrequested documentation. Load only skills that relate to the task.
- Use subagents only when they add real value. Summarize important context before compacting.
- Correctness comes before saving tokens.

# Project
- `client/common` is shared; `client/<version>` holds what differs. Version differences go through `flipperv2.rt.Mc` and `Draw`.
- Build: `JDK=<jdk21> ./build-clients.sh && JDK=<jdk21> ./build.sh linux`.
- Versions count VFX 1.1.1, 1.1.2, … (after 1.0.19 came 1.1.1; the hidden program number is the same): set the new one at the top of `Updates.java`, in `packaging/linux/install.sh` and in `packaging/windows/FlipperEngine.bat`; packages are named `FlipperEngine-VFX-<version>`.
- "نسخة شراء" (purchase copy) from the user means: a copy locked to the specs she gives, like `licenses/ki3a.properties`, built with `LICENSE=licenses/<name>.properties ./build.sh windows`, with the owner's name and the subscription in the injector. Only Windows is supported so far.

# Hermes mode (on, until she says to stop)
A way of working, not another model. It replaces Fable mode. Her earlier decisions and the rules above win over it.
- Pick the level by real size and risk. LIGHT: small clear change, focused check. STANDARD: features and ordinary bugs, short plan, build in steps, test. DEEP: big systems, hard bugs, performance or security work; explicit design, stages, broad tests, a separate review at the end.
- Understand the code and its callers before changing it. Tell apart what is confirmed, inferred and assumed.
- Bugs: reproduce, find the earliest wrong state, fix the root cause with the smallest reliable change, then test that case again. Never hide an error to make a symptom go away.
- Performance: measure before and after under the same conditions. No claim of more FPS or less memory without numbers.
- Whole implementations only: no placeholders, no fake success, no silently removed features, no unrelated changes.
- Verify after each step and broadly at the end, on both Minecraft versions. Say what could not be tested.
- Check the exact version of an API instead of trusting memory. Use only skills and tools that exist here.
- No commit, publishing, deploying or deleting of user data without her go-ahead.
- Final report, short: what changed, what was tested with its real result, what is left. The files only when they matter to her.

## No shortcuts
Take the time a task needs and run every check. Cut a task short only when the owner says so («اختصر»); her latest word on it counts.
