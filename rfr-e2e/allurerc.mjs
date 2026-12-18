import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = dirname(fileURLToPath(import.meta.url));

/** @type {import("allure").AllureConfig} */
export default {
  categories: [
    {
      name: "stand",
      matchers: [
        {
          statuses: ["failed", "broken"],
          message:
            "Stand not ready|net::ERR_|ECONNREFUSED|ConnectException|Connection refused|UnknownHostException|SocketTimeoutException|HttpConnectTimeoutException|Communications link failure",
        },
        {
          statuses: ["failed", "broken"],
          trace:
            "net::ERR_|ECONNREFUSED|ConnectException|UnknownHostException|SocketTimeoutException|HttpConnectTimeoutException|Communications link failure",
        },
      ],
    },
    {
      // After stand: unavailable MySQL is stand, not data.
      name: "data",
      matchers: [
        {
          statuses: ["broken"],
          trace:
            "BadSqlGrammarException|SQLSyntaxErrorException|DataIntegrityViolationException",
        },
      ],
    },
    {
      name: "visual",
      matchers: [
        {
          statuses: ["failed", "broken"],
          message: "does not match baseline|differencePercent|ScreenshotMismatchError",
        },
        {
          statuses: ["failed", "broken"],
          labels: { testClass: ".*Visual.*" },
        },
      ],
    },
  ],
  plugins: {
    awesome: {
      options: {},
    },
    failures: {
      // Absolute path: Allure 3 resolves plugins via require.resolve (relative import fails).
      import: join(root, "allure-plugins/failures/index.js"),
      options: {
        resultsDir: "build/allure-results",
        mdFileName: "failures.md",
        jsonFileName: "failures.json",
        writeToResultsDir: true,
      },
    },
  },
};
