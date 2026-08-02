#!/usr/bin/env node

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const toolDir = path.dirname(fileURLToPath(import.meta.url));
const fireRoot = path.resolve(toolDir, "..");
const source = fs.readFileSync(
  path.resolve(
    fireRoot,
    "..",
    "ios-app",
    "MaxPuzzles",
    "Modules",
    "CometWriter",
    "Engine",
    "LetterLibrary.swift",
  ),
  "utf8",
);

const glyphs = [];
let cursor = 0;
while ((cursor = source.indexOf("LetterGlyph(character:", cursor)) >= 0) {
  const open = source.indexOf("(", cursor);
  const close = matching(source, open, "(", ")");
  const body = source.slice(open + 1, close);
  const character = body.match(/character:\s*"([^"]+)"/)?.[1];
  const example = body.match(/exampleWord:\s*"([^"]+)"/)?.[1];
  const family = body.match(/family:\s*\.([A-Za-z]+)/)?.[1];
  const strokesStart = body.indexOf("strokes:");
  const bracketOpen = body.indexOf("[", strokesStart);
  const bracketClose = matching(body, bracketOpen, "[", "]");
  const strokesBody = body.slice(bracketOpen + 1, bracketClose);
  const strokes = parseStrokes(strokesBody);
  if (!character || !example || !family || strokes.length === 0) {
    throw new Error(`Could not parse glyph around ${cursor}`);
  }
  glyphs.push({ character, example, family, strokes });
  cursor = close + 1;
}

if (glyphs.length !== 62) throw new Error(`Expected 62 glyphs, found ${glyphs.length}`);
const output = path.join(fireRoot, "app", "src", "main", "assets", "comet_glyphs.json");
fs.writeFileSync(output, `${JSON.stringify({ version: 1, canvasHeight: 1.08, glyphs })}\n`);
console.log(`Ported ${glyphs.length} lowercase, uppercase and numeral glyphs`);

function parseStrokes(body) {
  const result = [];
  let index = 0;
  while (index < body.length) {
    const candidates = ["stroke(", "dot(", "circularStroke(", "ellipticalStroke("]
      .map((token) => ({ token, index: body.indexOf(token, index) }))
      .filter((candidate) => candidate.index >= 0)
      .sort((a, b) => a.index - b.index);
    if (candidates.length === 0) break;
    const candidate = candidates[0];
    const open = body.indexOf("(", candidate.index);
    const close = matching(body, open, "(", ")");
    const call = body.slice(open + 1, close);
    if (candidate.token === "stroke(") {
      const points = [...call.matchAll(/\((-?[\d.]+),\s*(-?[\d.]+)\)/g)].map((point) => [
        Number(point[1]),
        Number(point[2]),
      ]);
      result.push({ dot: false, points });
    } else if (candidate.token === "dot(") {
      const values = call.match(/(-?[\d.]+),\s*(-?[\d.]+)/);
      result.push({ dot: true, points: [[Number(values[1]), Number(values[2])]] });
    } else {
      const named = Object.fromEntries(
        [...call.matchAll(/([A-Za-z]+):\s*(-?[\d.]+)/g)].map((value) => [value[1], Number(value[2])]),
      );
      const horizontal = named.horizontalRadius ?? named.radius;
      const vertical = named.verticalRadius ?? named.radius;
      const steps = Math.max(
        1,
        Math.ceil(Math.abs(named.sweepDegrees) / (candidate.token === "circularStroke(" ? 4 : 8)),
      );
      const points = [];
      for (let step = 0; step <= steps; step += 1) {
        const amount = step / steps;
        const angle = ((named.startDegrees + named.sweepDegrees * amount) * Math.PI) / 180;
        points.push([
          Number((named.centerX + horizontal * Math.cos(angle)).toFixed(5)),
          Number((named.centerY + vertical * Math.sin(angle)).toFixed(5)),
        ]);
      }
      result.push({ dot: false, points });
    }
    index = close + 1;
  }
  return result;
}

function matching(text, start, openCharacter, closeCharacter) {
  let depth = 0;
  for (let index = start; index < text.length; index += 1) {
    if (text[index] === openCharacter) depth += 1;
    if (text[index] === closeCharacter) depth -= 1;
    if (depth === 0) return index;
  }
  throw new Error(`Unbalanced ${openCharacter}${closeCharacter} at ${start}`);
}
