import { mkdir, writeFile } from "node:fs/promises";
import { basename, isAbsolute, resolve } from "node:path";

const DEFAULT_CATEGORY = "uncategorized";
const DEFAULT_RESULTS_DIR = "build/allure-results";
const DEFAULT_MD = "failures.md";
const DEFAULT_JSON = "failures.json";

const NOISE_LINE = /^(Error\s*\{|name='|stack='|Call log:|-+\s*$)/i;
const SIGNAL_LINE =
  /net::ERR_|ECONNREFUSED|does not match baseline|ScreenshotMismatch|Stand not ready|Assertion|Exception|Error:|Timeout|differencePercent/i;

const toRegExp = (value) => (value instanceof RegExp ? value : new RegExp(value));

const matchObjectMatcher = (matcher, data) => {
  if (matcher.statuses && !matcher.statuses.includes(data.status)) {
    return false;
  }
  if (matcher.flaky !== undefined && matcher.flaky !== data.flaky) {
    return false;
  }
  if (matcher.labels) {
    for (const [labelName, expected] of Object.entries(matcher.labels)) {
      const re = toRegExp(expected);
      const values = data.labels
        .filter((label) => label.name === labelName)
        .map((label) => label.value ?? "");
      if (!values.some((value) => re.test(value))) {
        return false;
      }
    }
  }
  if (matcher.message !== undefined) {
    if (!toRegExp(matcher.message).test(data.message ?? "")) {
      return false;
    }
  }
  if (matcher.trace !== undefined) {
    if (!toRegExp(matcher.trace).test(data.trace ?? "")) {
      return false;
    }
  }
  if (matcher.transitions && !matcher.transitions.includes(data.transition)) {
    return false;
  }
  if (matcher.environments && !matcher.environments.includes(data.environment ?? "<Empty>")) {
    return false;
  }
  return true;
};

const matchCategoryMatcher = (matcher, data) => {
  if (typeof matcher === "function") {
    return matcher(data);
  }
  if (matcher && typeof matcher === "object") {
    return matchObjectMatcher(matcher, data);
  }
  return false;
};

const matchingDataOf = (result) => ({
  status: result.status,
  labels: Array.isArray(result.labels)
    ? result.labels.map((label) => ({ name: label.name, value: label.value ?? "" }))
    : [],
  message: result.error?.message,
  trace: result.error?.trace,
  flaky: result.flaky ?? false,
  duration: result.duration,
  transition: result.transition,
  environment: result.environment,
});

const categoryOf = (result, categories) => {
  const fromResult = result.categories?.[0];
  if (typeof fromResult === "string" && fromResult) {
    return fromResult;
  }
  if (fromResult?.name) {
    return fromResult.name;
  }
  const data = matchingDataOf(result);
  for (const category of categories ?? []) {
    const matchers = category.matchers ?? [];
    if (matchers.some((matcher) => matchCategoryMatcher(matcher, data))) {
      return category.name;
    }
  }
  return DEFAULT_CATEGORY;
};

const fingerprintOf = (message) => {
  const lines = String(message ?? "")
    .split("\n")
    .map((part) => part.trim())
    .filter(Boolean);
  const signal = lines.find((line) => SIGNAL_LINE.test(line) && !NOISE_LINE.test(line));
  const fallback = lines.find((line) => !NOISE_LINE.test(line));
  const line = signal ?? fallback ?? lines[0] ?? "(no message)";
  return line.length > 200 ? `${line.slice(0, 197)}...` : line;
};

const resultFileOf = (result) => {
  const fromMeta = result.sourceMetadata?.metadata?.originalFileName;
  if (fromMeta) {
    return basename(String(fromMeta));
  }
  return null;
};

const toEntry = (result, resultsDir, categories) => {
  const resultFile = resultFileOf(result);
  const message = result.error?.message ?? "";
  return {
    id: result.id,
    fullName: result.fullName ?? result.name,
    name: result.name,
    status: result.status,
    message,
    fingerprint: fingerprintOf(message),
    category: categoryOf(result, categories),
    resultFile,
    resultPath: resultFile ? `${resultsDir.replace(/\\/g, "/")}/${resultFile}` : null,
  };
};

const buildIndex = (failures, globalErrors, resultsDir) => {
  const groups = new Map();

  const push = (category, fingerprint, entry) => {
    if (!groups.has(category)) {
      groups.set(category, new Map());
    }
    const byFingerprint = groups.get(category);
    if (!byFingerprint.has(fingerprint)) {
      byFingerprint.set(fingerprint, []);
    }
    byFingerprint.get(fingerprint).push(entry);
  };

  for (const failure of failures) {
    push(failure.category, failure.fingerprint, failure);
  }

  for (const error of globalErrors) {
    const message = error.message ?? "";
    push("global", fingerprintOf(message), {
      id: null,
      fullName: "(global error)",
      name: "(global error)",
      status: "broken",
      message,
      fingerprint: fingerprintOf(message),
      category: "global",
      resultFile: null,
      resultPath: null,
    });
  }

  const sortedCategories = [...groups.keys()].sort((left, right) => {
    if (left === "global") {
      return 1;
    }
    if (right === "global") {
      return -1;
    }
    return left.localeCompare(right);
  });

  return {
    generatedAt: new Date().toISOString(),
    resultsDir: resultsDir.replace(/\\/g, "/"),
    total: failures.length,
    globalErrors: globalErrors.length,
    groups: sortedCategories.map((category) => {
      const byFingerprint = groups.get(category);
      const fingerprints = [...byFingerprint.entries()]
        .sort((left, right) => left[0].localeCompare(right[0]))
        .map(([fingerprint, items]) => ({
          fingerprint,
          count: items.length,
          failures: items.sort((left, right) =>
            String(left.fullName).localeCompare(String(right.fullName)),
          ),
        }));
      return {
        category,
        count: fingerprints.reduce((sum, item) => sum + item.count, 0),
        fingerprints,
      };
    }),
  };
};

const escapeMd = (text) =>
  String(text ?? "")
    .replace(/\|/g, "\\|")
    .replace(/\n/g, " ");

const renderMarkdown = (index) => {
  const lines = [
    `# Failures (${index.total})`,
    "",
    `Generated: ${index.generatedAt}`,
    "",
    `Results dir: \`${index.resultsDir}\``,
    "",
  ];

  if (index.total === 0 && index.globalErrors === 0) {
    lines.push("No failed or broken tests.");
    lines.push("");
    return `${lines.join("\n")}`;
  }

  for (const group of index.groups) {
    lines.push(`## ${group.category} (${group.count})`);
    lines.push("");
    for (const bucket of group.fingerprints) {
      lines.push(`### ${escapeMd(bucket.fingerprint)} (${bucket.count})`);
      lines.push("");
      for (const failure of bucket.failures) {
        const link = failure.resultFile
          ? `[${failure.resultFile}](${failure.resultFile})`
          : "_(no result json)_";
        lines.push(`- \`${failure.fullName}\` — **${failure.status}** — ${link}`);
        if (failure.message) {
          lines.push(`  - ${escapeMd(fingerprintOf(failure.message))}`);
        }
      }
      lines.push("");
    }
  }

  return `${lines.join("\n")}`;
};

const writeBesideResults = async (resultsDir, mdName, jsonName, md, json) => {
  const dir = isAbsolute(resultsDir) ? resultsDir : resolve(process.cwd(), resultsDir);
  await mkdir(dir, { recursive: true });
  await writeFile(resolve(dir, mdName), md, "utf8");
  await writeFile(resolve(dir, jsonName), json, "utf8");
  return dir;
};

export default class FailuresPlugin {
  constructor(options = {}) {
    this.options = options;
  }

  done = async (context, store) => {
    const {
      resultsDir = DEFAULT_RESULTS_DIR,
      mdFileName = DEFAULT_MD,
      jsonFileName = DEFAULT_JSON,
      writeToResultsDir = true,
    } = this.options;

    const failed = await store.failedTestResults();
    const globalErrors = (await store.allGlobalErrors?.()) ?? [];
    const categories = context.categories ?? [];
    const entries = failed.map((result) => toEntry(result, resultsDir, categories));
    const index = buildIndex(entries, globalErrors, resultsDir);
    const md = renderMarkdown(index);
    const json = `${JSON.stringify(index, null, 2)}\n`;

    await context.reportFiles.addFile(mdFileName, Buffer.from(md, "utf8"));
    await context.reportFiles.addFile(jsonFileName, Buffer.from(json, "utf8"));

    if (writeToResultsDir) {
      await writeBesideResults(resultsDir, mdFileName, jsonFileName, md, json);
    }
  };
}
