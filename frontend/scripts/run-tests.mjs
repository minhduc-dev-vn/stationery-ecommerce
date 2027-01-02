import { spawnSync } from "node:child_process";
import { rmSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import esbuild from "esbuild";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const frontendDir = path.resolve(__dirname, "..");
const outFile = path.join(frontendDir, ".tmp-httpClient.test.mjs");

let exitCode = 1;
try {
  await esbuild.build({
    entryPoints: [path.join(frontendDir, "tests", "httpClient.test.ts")],
    bundle: true,
    platform: "node",
    format: "esm",
    packages: "external",
    outfile: outFile,
  });

  const result = spawnSync(process.execPath, ["--test", outFile], {
    stdio: "inherit",
    cwd: frontendDir,
  });
  exitCode = result.status ?? 1;
} finally {
  rmSync(outFile, { force: true });
}

process.exit(exitCode);
