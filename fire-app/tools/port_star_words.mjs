#!/usr/bin/env node

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const toolDir = path.dirname(fileURLToPath(import.meta.url));
const fireRoot = path.resolve(toolDir, "..");
const sourcePath = path.resolve(
  fireRoot,
  "..",
  "ios-app",
  "MaxPuzzles",
  "Modules",
  "StarSpeller",
  "StarSpellerViews.swift",
);
const source = fs.readFileSync(sourcePath, "utf8");
const output = path.join(fireRoot, "app", "src", "main", "assets", "star_words.json");

function stringArray(name) {
  const match = source.match(new RegExp(`static let ${name} = \\[([\\s\\S]*?)\\n    \\]`));
  if (!match) throw new Error(`Missing ${name}`);
  return [...match[1].matchAll(/"([^"]+)"/g)].map((item) => item[1]);
}

const days = stringArray("englandYearOneDays");
const tricky = stringArray("englandYearOneCommonExceptionWords");
const patterns = stringArray("englandYearOnePatternWords");
const starter = stringArray("starterPhonicsWords");
const contextBody = source.match(
  /static let contextSentences: \[String: String\] = \[([\s\S]*?)\n    \]/,
)?.[1];
if (!contextBody) throw new Error("Missing context sentences");
const contexts = Object.fromEntries(
  [...contextBody.matchAll(/"([^"]+)":\s*"([^"]+)"/g)].map((entry) => [entry[1], entry[2]]),
);
const soundPatterns = patterns.filter((word) => !starter.includes(word));
const mixed = [...days, ...tricky, ...patterns];
if (Object.keys(contexts).length !== new Set(mixed.map((word) => word.toLowerCase())).size) {
  throw new Error("Every built-in word must have one context sentence");
}

fs.writeFileSync(
  output,
  `${JSON.stringify({ version: 1, groups: { starter, soundPatterns, tricky, days, mixed }, contexts })}\n`,
);
console.log(`Ported ${mixed.length} Year 1 word entries and ${Object.keys(contexts).length} contexts`);
