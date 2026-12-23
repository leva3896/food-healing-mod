# Development and release

Target Food Healing RPG for Minecraft 1.20.1, Forge 47.4.20 and JDK 17. Preserve the `foodhealing` identity, migration behavior, stable skill IDs, client/server contract and existing gameplay. Validate all progression, purchases, inventory changes and ownership on the server. Rebuild only modifiers owned by this mod. Prevent repeated rewards, losses, overflow and cross-player state changes.

Preserve optional dependency guards and the compatibility fixes for previously tested packs, ATM9 Expert and ATM9. Retain support for Fuel Goes Here and FastWorkbench 8.0.4. Verify the selected recipe, input payment, remainders, delivered food and per-player pending balance. Keep private patches, verification fixtures, worlds, personal identifiers and credentials out of distributed files.

Follow BUILD.md, use `--no-daemon` for verification and compare the independent build to the accepted artifact. Test affected paths in isolation, including absence of optional integrations. Record the exact artifact hash, environment, observed results and untested cases. Track child process ownership, save servers with `save-all flush` then `stop`, close owned clients and helpers and verify saves and exit on all paths.

Review selected files, staged changes, history, license, compatibility notes and checksums before publication. Publish only the accepted binary as `Food-Healing-RPG v{version}.jar` after explicit release approval. Keep the MIT grant for original work distinct from third-party terms. Preserve upstream credits, verify redistribution rights for assets, and block publication while rights or safety checks remain unresolved.
