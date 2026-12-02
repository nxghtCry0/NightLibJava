#!/usr/bin/env python3
"""
NightLib GitBook Static Viewer Builder
======================================
Reads `gitbook-docs.yaml`, every configured space's `SUMMARY.md`, and every
Markdown page, then emits a single self-contained, zero-external-dependency
HTML documentation browser at `docs/index.html`.

Works identically when opened directly via `file:///.../docs/index.html`
(zero CORS / fetch calls) or served over HTTP.

Usage:
    python docs/build-viewer.py
    python docs/build-viewer.py --strict
    python docs/build-viewer.py --config gitbook-docs.yaml --output docs/index.html
"""

from __future__ import annotations

import argparse
import json
import os
import posixpath
import re
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple


# ---------------------------------------------------------------------------
# Minimal stdlib-only YAML subset parser (fallback when PyYAML is absent)
# ---------------------------------------------------------------------------

def _parse_yaml_scalar(raw: str) -> Any:
    val = raw.strip()
    if val == "" or val in ("null", "Null", "NULL", "~"):
        return None
    if val in ("true", "True", "TRUE"):
        return True
    if val in ("false", "False", "FALSE"):
        return False
    if len(val) >= 2 and val[0] == '"' and val[-1] == '"':
        inner = val[1:-1]
        return (
            inner.replace('\\"', '"')
            .replace("\\n", "\n")
            .replace("\\t", "\t")
            .replace("\\\\", "\\")
        )
    if len(val) >= 2 and val[0] == "'" and val[-1] == "'":
        return val[1:-1].replace("''", "'")
    if re.fullmatch(r"-?\d+", val):
        try:
            return int(val)
        except ValueError:
            pass
    if re.fullmatch(r"-?\d+\.\d+", val):
        try:
            return float(val)
        except ValueError:
            pass
    return val


def _strip_yaml_comment(line: str) -> str:
    in_single = False
    in_double = False
    escaped = False
    for idx, ch in enumerate(line):
        if escaped:
            escaped = False
            continue
        if ch == "\\" and in_double:
            escaped = True
            continue
        if ch == "'" and not in_double:
            in_single = not in_single
        elif ch == '"' and not in_single:
            in_double = not in_double
        elif ch == "#" and not in_single and not in_double:
            if idx == 0 or line[idx - 1].isspace():
                return line[:idx].rstrip()
    return line.rstrip()


def _split_yaml_kv(text: str) -> Optional[Tuple[str, str]]:
    in_single = False
    in_double = False
    escaped = False
    for idx, ch in enumerate(text):
        if escaped:
            escaped = False
            continue
        if ch == "\\" and in_double:
            escaped = True
            continue
        if ch == "'" and not in_double:
            in_single = not in_single
        elif ch == '"' and not in_single:
            in_double = not in_double
        elif ch == ":" and not in_single and not in_double:
            nxt = text[idx + 1] if idx + 1 < len(text) else ""
            if nxt == "" or nxt.isspace():
                key = text[:idx].strip()
                if len(key) >= 2 and key[0] == key[-1] and key[0] in ("'", '"'):
                    key = key[1:-1]
                return key, text[idx + 1 :].strip()
    return None


def parse_yaml_stdlib(content: str) -> Any:
    """Clean indentation-based YAML parser supporting gitbook-docs.yaml structures."""
    lines: List[Tuple[int, str]] = []
    for raw in content.splitlines():
        cleaned = _strip_yaml_comment(raw)
        if not cleaned.strip():
            continue
        indent = len(cleaned) - len(cleaned.lstrip(" "))
        lines.append((indent, cleaned.lstrip(" ")))

    if not lines:
        return {}

    def parse_block(idx: int, min_indent: int) -> Tuple[Any, int]:
        if idx >= len(lines):
            return {}, idx
        first_indent, first_text = lines[idx]
        if first_text == "-" or first_text.startswith("- "):
            return parse_seq(idx, first_indent)
        return parse_map(idx, first_indent)

    def parse_seq(idx: int, seq_indent: int) -> Tuple[List[Any], int]:
        items: List[Any] = []
        n = len(lines)
        while idx < n:
            indent, text = lines[idx]
            if indent < seq_indent:
                break
            if indent > seq_indent or not (text == "-" or text.startswith("- ")):
                break
            rest = text[1:].lstrip(" ") if len(text) > 1 else ""
            item_indent = indent + 2
            idx += 1
            if not rest:
                if idx < n and lines[idx][0] > indent:
                    val, idx = parse_block(idx, lines[idx][0])
                    items.append(val)
                else:
                    items.append(None)
                continue

            kv = _split_yaml_kv(rest)
            if kv is not None:
                k, v_raw = kv
                obj: Dict[str, Any] = {}
                if v_raw != "":
                    obj[k] = _parse_yaml_scalar(v_raw)
                else:
                    if idx < n and lines[idx][0] > item_indent:
                        obj[k], idx = parse_block(idx, lines[idx][0])
                    elif idx < n and lines[idx][0] == item_indent and (
                        lines[idx][1] == "-" or lines[idx][1].startswith("- ")
                    ):
                        obj[k], idx = parse_seq(idx, lines[idx][0])
                    else:
                        obj[k] = None
                while idx < n and lines[idx][0] >= item_indent:
                    cur_indent, cur_text = lines[idx]
                    if cur_indent != item_indent:
                        break
                    if cur_text == "-" or cur_text.startswith("- "):
                        break
                    kv2 = _split_yaml_kv(cur_text)
                    if kv2 is None:
                        idx += 1
                        continue
                    k2, v2_raw = kv2
                    idx += 1
                    if v2_raw != "":
                        obj[k2] = _parse_yaml_scalar(v2_raw)
                    else:
                        if idx < n and lines[idx][0] > cur_indent:
                            obj[k2], idx = parse_block(idx, lines[idx][0])
                        elif idx < n and lines[idx][0] == cur_indent and (
                            lines[idx][1] == "-" or lines[idx][1].startswith("- ")
                        ):
                            obj[k2], idx = parse_seq(idx, lines[idx][0])
                        else:
                            obj[k2] = None
                items.append(obj)
            else:
                items.append(_parse_yaml_scalar(rest))
        return items, idx

    def parse_map(idx: int, map_indent: int) -> Tuple[Dict[str, Any], int]:
        obj: Dict[str, Any] = {}
        n = len(lines)
        while idx < n:
            indent, text = lines[idx]
            if indent < map_indent:
                break
            if indent > map_indent:
                break
            if text == "-" or text.startswith("- "):
                break
            kv = _split_yaml_kv(text)
            if kv is None:
                idx += 1
                continue
            k, v_raw = kv
            idx += 1
            if v_raw in ("|", ">", "|-", ">-"):
                block_lines: List[str] = []
                block_indent: Optional[int] = None
                while idx < n and lines[idx][0] > indent:
                    if block_indent is None:
                        block_indent = lines[idx][0]
                    pad = " " * max(0, lines[idx][0] - block_indent)
                    block_lines.append(pad + lines[idx][1])
                    idx += 1
                obj[k] = ("\n" if v_raw.startswith("|") else " ").join(block_lines)
            elif v_raw != "":
                obj[k] = _parse_yaml_scalar(v_raw)
            else:
                if idx < n and lines[idx][0] > indent:
                    obj[k], idx = parse_block(idx, lines[idx][0])
                elif idx < n and lines[idx][0] == indent and (
                    lines[idx][1] == "-" or lines[idx][1].startswith("- ")
                ):
                    obj[k], idx = parse_seq(idx, lines[idx][0])
                else:
                    obj[k] = None
        return obj, idx

    result, _ = parse_block(0, lines[0][0])
    return result


def load_yaml_file(path: Path) -> Dict[str, Any]:
    text = path.read_text(encoding="utf-8")
    try:
        import yaml  # type: ignore

        data = yaml.safe_load(text)
        if not isinstance(data, dict):
            raise ValueError(f"{path} did not parse to a YAML mapping")
        return data
    except ImportError:
        data = parse_yaml_stdlib(text)
        if not isinstance(data, dict):
            raise ValueError(f"{path} did not parse to a YAML mapping")
        return data


# ---------------------------------------------------------------------------
# GitBook config validation (stdlib-only, mirrors GitBook Git Sync rules)
# ---------------------------------------------------------------------------

def validate_gitbook_config(config: Dict[str, Any]) -> List[str]:
    errors: List[str] = []
    if not isinstance(config, dict):
        return ["Root config must be a YAML object."]

    version = config.get("version", 1)
    if version != 1:
        errors.append(f"Unsupported version: {version!r} (expected 1).")

    site = config.get("site")
    if not isinstance(site, dict):
        errors.append("Missing required 'site' object.")
        return errors

    title = site.get("title")
    if not isinstance(title, str) or not title.strip():
        errors.append("site.title must be a non-empty string.")

    structure = site.get("structure")
    if not isinstance(structure, list) or not structure:
        errors.append("site.structure must be a non-empty list.")
        return errors

    seen_keys: set[str] = set()
    dir_languages: Dict[str, Optional[str]] = {}
    has_sections = any(
        isinstance(n, dict) and n.get("type") in ("section", "section-group")
        for n in structure
    )
    default_section_count = 0
    top_space_defaults = 0
    top_paths: set[str] = set()

    def check_key(node: Dict[str, Any], ctx: str) -> None:
        key = node.get("key")
        if not isinstance(key, str) or not key.strip():
            errors.append(f"{ctx}: missing non-empty 'key'.")
            return
        if key in seen_keys:
            errors.append(f"{ctx}: duplicate key {key!r}.")
        seen_keys.add(key)

    def check_space(node: Dict[str, Any], sibling_paths: set[str], ctx: str) -> bool:
        check_key(node, ctx)
        if not isinstance(node.get("title"), str) or not node["title"].strip():
            errors.append(f"{ctx}: space missing non-empty 'title'.")
        sp_path = node.get("path")
        if not isinstance(sp_path, str) or not sp_path.strip():
            errors.append(f"{ctx}: space missing non-empty 'path'.")
        elif sp_path in sibling_paths:
            errors.append(f"{ctx}: duplicate sibling space path {sp_path!r}.")
        else:
            sibling_paths.add(sp_path)

        content = node.get("content")
        if not isinstance(content, dict) or "directory" not in content:
            errors.append(f"{ctx}: space missing 'content.directory'.")
        else:
            directory = content.get("directory")
            lang = content.get("language")
            if directory is not None:
                if not isinstance(directory, str) or not directory.strip():
                    errors.append(f"{ctx}: content.directory must be a non-empty string or null.")
                elif ".." in directory.replace("\\", "/").split("/"):
                    errors.append(f"{ctx}: content.directory must not contain '..': {directory!r}.")
                else:
                    if directory in dir_languages and dir_languages[directory] != lang:
                        errors.append(
                            f"{ctx}: conflicting languages for directory {directory!r}."
                        )
                    dir_languages[directory] = lang
        return node.get("default") is True

    for i, node in enumerate(structure):
        if not isinstance(node, dict):
            errors.append(f"structure[{i}]: node must be an object.")
            continue
        ntype = node.get("type")
        ctx = f"structure[{i}]({node.get('key', '?')})"
        if ntype == "section":
            check_key(node, ctx)
            sec_path = node.get("path")
            if not isinstance(sec_path, str) or not sec_path.strip():
                errors.append(f"{ctx}: section missing 'path'.")
            elif sec_path in top_paths:
                errors.append(f"{ctx}: duplicate top-level path {sec_path!r}.")
            else:
                top_paths.add(sec_path)
            if node.get("default") is True:
                default_section_count += 1
            children = node.get("children", [])
            if not isinstance(children, list) or not children:
                errors.append(f"{ctx}: section must contain at least one child space.")
            else:
                sp_defaults = 0
                sp_paths: set[str] = set()
                for j, child in enumerate(children):
                    if not isinstance(child, dict) or child.get("type") != "space":
                        errors.append(f"{ctx}.children[{j}]: section can hold only spaces.")
                        continue
                    if check_space(child, sp_paths, f"{ctx}.children[{j}]"):
                        sp_defaults += 1
                if sp_defaults != 1:
                    errors.append(
                        f"{ctx}: section must mark exactly 1 default space (found {sp_defaults})."
                    )
        elif ntype == "space":
            if has_sections:
                errors.append(f"{ctx}: top-level spaces cannot be mixed with sections.")
            if check_space(node, top_paths, ctx):
                top_space_defaults += 1
        elif ntype in ("section-group", "external-link"):
            check_key(node, ctx)
        else:
            errors.append(f"{ctx}: unknown node type {ntype!r}.")

    if has_sections and default_section_count != 1:
        errors.append(
            f"Site with sections must mark exactly 1 default section (found {default_section_count})."
        )
    if not has_sections and top_space_defaults != 1:
        errors.append(
            f"Site without sections must mark exactly 1 default space (found {top_space_defaults})."
        )
    return errors


# ---------------------------------------------------------------------------
# Markdown Frontmatter, Slugs, Headings, SUMMARY.md & Link Extraction
# ---------------------------------------------------------------------------

FRONTMATTER_RE = re.compile(r"\A---[ \t]*\r?\n(.*?)\r?\n---[ \t]*(?:\r?\n|\Z)", re.DOTALL)
FENCE_OPEN_RE = re.compile(r"^[ \t]*(`{3,}|~{3,})(.*)$")
HEADING_RE = re.compile(r"^(#{1,6})[ \t]+(.+?)[ \t]*#*[ \t]*$")
MD_LINK_RE = re.compile(r"(?<!!)\[([^\]]+)\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")


def slugify_heading(text: str, seen: Dict[str, int]) -> str:
    # Strip inline markdown formatting for clean GitHub/GitBook-style anchor slugs
    plain = re.sub(r"`([^`]+)`", r"\1", text)
    plain = re.sub(r"!\[([^\]]*)\]\([^)]*\)", r"\1", plain)
    plain = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", plain)
    plain = re.sub(r"[*_~]", "", plain)
    plain = re.sub(r"<[^>]+>", "", plain)
    slug = plain.strip().lower()
    slug = re.sub(r"[^\w\s-]", "", slug)
    slug = re.sub(r"[\s_]+", "-", slug)
    slug = re.sub(r"-{2,}", "-", slug).strip("-")
    if not slug:
        slug = "section"
    count = seen.get(slug, 0)
    seen[slug] = count + 1
    return slug if count == 0 else f"{slug}-{count}"


def parse_frontmatter(raw_md: str) -> Tuple[Dict[str, str], str]:
    text = raw_md.lstrip("\ufeff")
    match = FRONTMATTER_RE.match(text)
    if not match:
        return {}, text
    fm_block = match.group(1)
    body = text[match.end() :]
    meta: Dict[str, str] = {}
    lines = fm_block.splitlines()
    i = 0
    while i < len(lines):
        line = lines[i]
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            i += 1
            continue
        kv = _split_yaml_kv(stripped)
        if kv:
            k, v = kv
            if v in (">-", ">", "|-", "|"):
                buf: List[str] = []
                i += 1
                while i < len(lines) and (lines[i].startswith(" ") or lines[i].startswith("\t") or not lines[i].strip()):
                    buf.append(lines[i].strip())
                    i += 1
                meta[k] = (" " if v.startswith(">") else "\n").join(b for b in buf if b)
                continue
            val = _parse_yaml_scalar(v)
            meta[k] = "" if val is None else str(val)
        i += 1
    return meta, body


def extract_headings_and_search_text(body: str) -> Tuple[Optional[str], List[Dict[str, Any]], str]:
    """Extract first H1, TOC headings (h2-h3 + all for search), and clean plain search text."""
    first_h1: Optional[str] = None
    headings: List[Dict[str, Any]] = []
    seen_slugs: Dict[str, int] = {}
    search_chunks: List[str] = []

    in_fence = False
    fence_char = ""
    fence_len = 0

    for line in body.splitlines():
        if not in_fence:
            fm = FENCE_OPEN_RE.match(line)
            if fm:
                in_fence = True
                fence_char = fm.group(1)[0]
                fence_len = len(fm.group(1))
                continue
        else:
            stripped = line.lstrip(" \t")
            if stripped.startswith(fence_char * fence_len) and stripped.strip(fence_char + " \t") == "":
                in_fence = False
                continue
            # Keep code identifiers searchable!
            if stripped:
                search_chunks.append(stripped)
            continue

        hm = HEADING_RE.match(line)
        if hm:
            level = len(hm.group(1))
            raw_title = hm.group(2).strip()
            clean_title = re.sub(r"`([^`]+)`", r"\1", raw_title)
            clean_title = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", clean_title)
            clean_title = re.sub(r"[*_~]", "", clean_title).strip()
            slug = slugify_heading(raw_title, seen_slugs)
            if level == 1 and first_h1 is None:
                first_h1 = clean_title
            else:
                headings.append({"level": level, "text": clean_title, "id": slug})
            search_chunks.append(clean_title)
            continue

        # Strip GitBook tags from search text
        cleaned = re.sub(r"\{%\s*.*?\s*%\}", " ", line)
        cleaned = re.sub(r"!\[([^\]]*)\]\([^)]*\)", r"\1", cleaned)
        cleaned = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", cleaned)
        cleaned = re.sub(r"[*_~`>#|]", " ", cleaned)
        cleaned = re.sub(r"\s+", " ", cleaned).strip()
        if cleaned and not re.fullmatch(r"[-:= ]+", cleaned):
            search_chunks.append(cleaned)

    plain = re.sub(r"\s+", " ", " ".join(search_chunks)).strip()
    return first_h1, headings, plain


def extract_relative_md_links(body: str) -> List[str]:
    links: List[str] = []
    in_fence = False
    fence_char = ""
    fence_len = 0
    for line in body.splitlines():
        if not in_fence:
            fm = FENCE_OPEN_RE.match(line)
            if fm:
                in_fence = True
                fence_char = fm.group(1)[0]
                fence_len = len(fm.group(1))
                continue
        else:
            stripped = line.lstrip(" \t")
            if stripped.startswith(fence_char * fence_len) and stripped.strip(fence_char + " \t") == "":
                in_fence = False
            continue
        # Remove inline code spans before scanning links
        line_no_code = re.sub(r"`+[^`]*`+", "", line)
        for m in MD_LINK_RE.finditer(line_no_code):
            href = m.group(2).strip()
            if href.startswith(("http://", "https://", "mailto:", "#")):
                continue
            target = href.split("#", 1)[0].split("?", 1)[0]
            if target.lower().endswith(".md"):
                links.append(target)
    return links


def normalize_rel_posix(path_str: str) -> str:
    p = path_str.replace("\\", "/")
    p = posixpath.normpath(p)
    if p.startswith("./"):
        p = p[2:]
    return p


def file_to_page_slug(rel_md_path: str) -> str:
    norm = normalize_rel_posix(rel_md_path)
    if norm.lower() == "readme.md":
        return ""
    if norm.lower().endswith("/readme.md"):
        return norm[: -len("/readme.md")]
    if norm.lower().endswith(".md"):
        return norm[:-3]
    return norm


def humanize_slug(name: str) -> str:
    base = Path(name).stem
    if base.lower() == "readme":
        return "Overview"
    return " ".join(w.capitalize() for w in re.split(r"[-_]+", base) if w)


def parse_summary_md(summary_text: str) -> Tuple[List[Dict[str, Any]], List[str]]:
    """
    Parse GitBook SUMMARY.md into a hierarchical navigation tree.
    Supports `## Group` headings and nested `* [Title](file.md)` items.
    Returns (nav_tree, ordered_file_paths).
    """
    tree: List[Dict[str, Any]] = []
    ordered_files: List[str] = []
    seen_files: set[str] = set()

    current_group: Optional[Dict[str, Any]] = None
    # Stack of (indent_spaces, item_dict)
    stack: List[Tuple[int, Dict[str, Any]]] = []

    list_item_re = re.compile(r"^([ \t]*)[*+-][ \t]+(.+)$")
    link_re = re.compile(r"^\[([^\]]+)\]\(([^)]+)\)(?:\s*)$")

    for raw_line in summary_text.splitlines():
        stripped = raw_line.strip()
        if not stripped:
            continue
        # Ignore top-level # Table of contents heading
        if re.match(r"^#[ \t]+", stripped):
            continue
        # Group header: ## Section Title
        gm = re.match(r"^##+[ \t]+(.+?)[ \t]*#*$", stripped)
        if gm:
            group_node: Dict[str, Any] = {
                "kind": "group",
                "title": gm.group(1).strip(),
                "children": [],
            }
            tree.append(group_node)
            current_group = group_node
            stack.clear()
            continue

        lm = list_item_re.match(raw_line.replace("\t", "  "))
        if not lm:
            continue
        indent = len(lm.group(1))
        body = lm.group(2).strip()

        item: Dict[str, Any]
        lkm = link_re.match(body)
        if lkm:
            title = lkm.group(1).strip()
            href = lkm.group(2).strip()
            if href.startswith(("http://", "https://")):
                item = {
                    "kind": "external",
                    "title": title,
                    "url": href,
                    "children": [],
                }
            else:
                file_part = href.split("#", 1)[0].split("?", 1)[0]
                anchor_part = href.split("#", 1)[1] if "#" in href else ""
                rel_file = normalize_rel_posix(file_part)
                slug = file_to_page_slug(rel_file)
                item = {
                    "kind": "page",
                    "title": title,
                    "file": rel_file,
                    "slug": slug,
                    "anchor": anchor_part,
                    "children": [],
                }
                if rel_file not in seen_files:
                    seen_files.add(rel_file)
                    ordered_files.append(rel_file)
        else:
            # Non-linked folder/group label
            item = {
                "kind": "label",
                "title": body,
                "children": [],
            }

        while stack and stack[-1][0] >= indent:
            stack.pop()

        if stack:
            stack[-1][1]["children"].append(item)
        elif current_group is not None:
            current_group["children"].append(item)
        else:
            tree.append(item)

        stack.append((indent, item))

    return tree, ordered_files


# ---------------------------------------------------------------------------
# Workspace & Project Metadata Discovery
# ---------------------------------------------------------------------------

def read_gradle_metadata(repo_root: Path) -> Dict[str, str]:
    props_path = repo_root / "gradle.properties"
    meta: Dict[str, str] = {}
    if not props_path.is_file():
        return meta
    for line in props_path.read_text(encoding="utf-8", errors="replace").splitlines():
        s = line.strip()
        if not s or s.startswith("#") or "=" not in s:
            continue
        k, v = s.split("=", 1)
        meta[k.strip()] = v.strip()
    return meta


def read_java_version(repo_root: Path) -> str:
    build_gradle = repo_root / "build.gradle"
    if not build_gradle.is_file():
        return ""
    text = build_gradle.read_text(encoding="utf-8", errors="replace")
    m = re.search(r"options\.release\s*=\s*(\d+)", text)
    if m:
        return m.group(1)
    m = re.search(r"JavaVersion\.VERSION_(\d+)", text)
    if m:
        return m.group(1)
    return ""


def resolve_content_dir(repo_root: Path, directory: str) -> Path:
    cleaned = directory.replace("\\", "/")
    if cleaned.startswith("/"):
        cleaned = cleaned.lstrip("/")
    return (repo_root / cleaned).resolve()


# ---------------------------------------------------------------------------
# Site Data Collector
# ---------------------------------------------------------------------------

def build_site_payload(
    repo_root: Path, config_path: Path
) -> Tuple[Dict[str, Any], List[str], List[str]]:
    """
    Parse gitbook-docs.yaml + all spaces and return (payload, warnings, errors).
    """
    warnings: List[str] = []
    errors: List[str] = []

    config = load_yaml_file(config_path)
    errors.extend(validate_gitbook_config(config))

    site_cfg = config.get("site", {})
    site_title = site_cfg.get("title", "Documentation")
    structure = site_cfg.get("structure", [])
    gradle_meta = read_gradle_metadata(repo_root)
    java_version = read_java_version(repo_root)

    sections_out: List[Dict[str, Any]] = []
    # Map repo-relative posix path (lowercased and exact) -> route string "#/sec/space/slug"
    file_to_route: Dict[str, str] = {}
    all_pages_for_link_check: List[Tuple[str, Path, str, str]] = []

    def process_space(
        sp_node: Dict[str, Any], section_path: str, section_title: str
    ) -> Dict[str, Any]:
        sp_key = sp_node.get("key", "")
        sp_title = sp_node.get("title", sp_key)
        sp_path = sp_node.get("path", sp_key)
        sp_default = sp_node.get("default") is True
        sp_hidden = sp_node.get("hidden") is True
        content = sp_node.get("content", {}) or {}
        dir_spec = content.get("directory")
        language = content.get("language", "en")

        space_obj: Dict[str, Any] = {
            "key": sp_key,
            "title": sp_title,
            "path": sp_path,
            "default": sp_default,
            "hidden": sp_hidden,
            "directory": dir_spec,
            "language": language,
            "missing": False,
            "nav": [],
            "order": [],
            "pages": {},
        }

        if not dir_spec:
            warnings.append(f"Space '{sp_title}' ({sp_key}) has no repository directory.")
            space_obj["missing"] = True
            return space_obj

        sp_dir = resolve_content_dir(repo_root, dir_spec)
        if not sp_dir.is_dir():
            warnings.append(
                f"Space '{sp_title}' ({sp_key}): directory not found: {dir_spec}"
            )
            space_obj["missing"] = True
            return space_obj

        # Discover all markdown files in this space (excluding SUMMARY.md)
        disk_md_files: Dict[str, Path] = {}
        for md_path in sorted(sp_dir.rglob("*.md")):
            rel = md_path.relative_to(sp_dir).as_posix()
            if rel.lower() == "summary.md":
                continue
            disk_md_files[rel] = md_path

        summary_path = sp_dir / "SUMMARY.md"
        nav_tree: List[Dict[str, Any]] = []
        ordered_files: List[str] = []

        if summary_path.is_file():
            nav_tree, ordered_files = parse_summary_md(
                summary_path.read_text(encoding="utf-8")
            )
            # Check for broken SUMMARY.md entries
            for ref in ordered_files:
                if ref not in disk_md_files:
                    warnings.append(
                        f"Space '{sp_title}': SUMMARY.md links to missing file '{ref}'."
                    )
            # Check for README.md presence
            if not any(k.lower() == "readme.md" for k in disk_md_files):
                warnings.append(f"Space '{sp_title}': missing README.md.")
            # Warn about .md files on disk not listed in SUMMARY.md
            listed_lower = {f.lower() for f in ordered_files}
            for rel in disk_md_files:
                if rel.lower() not in listed_lower:
                    warnings.append(
                        f"Space '{sp_title}': '{rel}' is on disk but not listed in SUMMARY.md."
                    )
        else:
            warnings.append(f"Space '{sp_title}': SUMMARY.md not found (auto-indexing).")
            # Auto-build nav with README.md first
            sorted_rels = sorted(
                disk_md_files.keys(),
                key=lambda r: (0 if r.lower() == "readme.md" else 1, r.lower()),
            )
            for rel in sorted_rels:
                slug = file_to_page_slug(rel)
                ordered_files.append(rel)
                nav_tree.append(
                    {
                        "kind": "page",
                        "title": humanize_slug(rel),
                        "file": rel,
                        "slug": slug,
                        "anchor": "",
                        "children": [],
                    }
                )

        # Build summary title lookup so pages can fall back cleanly
        summary_titles: Dict[str, str] = {}

        def collect_titles(nodes: List[Dict[str, Any]]) -> None:
            for n in nodes:
                if n.get("kind") == "page" and n.get("file"):
                    summary_titles[n["file"]] = n["title"]
                collect_titles(n.get("children", []))

        collect_titles(nav_tree)

        # Load every markdown file on disk in this space
        pages_map: Dict[str, Dict[str, Any]] = {}
        for rel, md_path in disk_md_files.items():
            raw = md_path.read_text(encoding="utf-8")
            fm, body = parse_frontmatter(raw)
            first_h1, headings, search_text = extract_headings_and_search_text(body)
            slug = file_to_page_slug(rel)
            title = (
                fm.get("title")
                or first_h1
                or summary_titles.get(rel)
                or humanize_slug(rel)
            )
            repo_rel = md_path.relative_to(repo_root).as_posix()
            route = (
                f"#/{section_path}/{sp_path}"
                if slug == ""
                else f"#/{section_path}/{sp_path}/{slug}"
            )
            file_to_route[repo_rel] = route
            file_to_route[repo_rel.lower()] = route

            pages_map[slug] = {
                "slug": slug,
                "file": rel,
                "repoPath": repo_rel,
                "title": title,
                "description": fm.get("description", ""),
                "frontmatter": fm,
                "headings": headings,
                "markdown": body,
                "searchText": search_text,
            }
            all_pages_for_link_check.append((sp_title, md_path, repo_rel, body))

        # Order slugs matching existing pages in SUMMARY.md order
        ordered_slugs: List[str] = []
        for rel in ordered_files:
            slug = file_to_page_slug(rel)
            if slug in pages_map and slug not in ordered_slugs:
                ordered_slugs.append(slug)

        space_obj["nav"] = nav_tree
        space_obj["order"] = ordered_slugs
        space_obj["pages"] = pages_map
        return space_obj

    # Normalize sections (also supports flat top-level spaces gracefully)
    flat_spaces: List[Dict[str, Any]] = []
    for node in structure:
        ntype = node.get("type")
        if ntype == "section":
            sec_path = node.get("path", node.get("key", ""))
            sec_title = node.get("title", sec_path)
            spaces_list = [
                process_space(ch, sec_path, sec_title)
                for ch in node.get("children", [])
                if ch.get("type") == "space"
            ]
            sections_out.append(
                {
                    "key": node.get("key", ""),
                    "title": sec_title,
                    "path": sec_path,
                    "icon": node.get("icon", "book-open"),
                    "description": node.get("description", ""),
                    "default": node.get("default") is True,
                    "spaces": spaces_list,
                }
            )
        elif ntype == "space":
            flat_spaces.append(process_space(node, "docs", site_title))

    if flat_spaces:
        sections_out.insert(
            0,
            {
                "key": "section-root",
                "title": site_title,
                "path": "docs",
                "icon": "book-open",
                "description": "",
                "default": True,
                "spaces": flat_spaces,
            },
        )

    # Validate relative .md links across all pages
    for sp_title, md_path, repo_rel, body in all_pages_for_link_check:
        parent_dir = posixpath.dirname(repo_rel)
        for rel_target in extract_relative_md_links(body):
            if rel_target.startswith("/"):
                resolved = normalize_rel_posix(rel_target.lstrip("/"))
            else:
                resolved = normalize_rel_posix(posixpath.join(parent_dir, rel_target))
            if resolved not in file_to_route and resolved.lower() not in file_to_route:
                warnings.append(
                    f"Broken link in {repo_rel}: '{rel_target}' -> '{resolved}' not found."
                )

    payload: Dict[str, Any] = {
        "siteTitle": site_title,
        "version": gradle_meta.get("version", ""),
        "minecraftVersion": gradle_meta.get("minecraft_version", ""),
        "javaVersion": java_version,
        "builtAt": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
        "sections": sections_out,
        "fileToRoute": file_to_route,
    }
    return payload, warnings, errors


def safe_json_for_script(data: Any) -> str:
    raw = json.dumps(data, ensure_ascii=False, separators=(",", ":"))
    return (
        raw.replace("</", "<\\/")
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
    )


# ---------------------------------------------------------------------------
# Self-Contained Offline/Online GitBook-Grade HTML Template
# ---------------------------------------------------------------------------

HTML_TEMPLATE = r"""<!DOCTYPE html>
<html lang="en" data-theme="dark">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>__SITE_TITLE__ Documentation</title>
<style>
/* ==========================================================================
   NightLib Documentation Viewer — Dark Glass (Obsidian) & Crisp Light Mode
   Zero external fonts / zero external CDNs — 100% offline & file:// ready
   ========================================================================== */
:root {
  --font-sans: "Inter", "Satoshi", -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  --font-mono: "JetBrains Mono", "Cascadia Code", "Fira Code", ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;

  --header-h: 60px;
  --sidebar-w: 280px;
  --toc-w: 236px;
  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 14px;
  --ease: cubic-bezier(0.22, 1, 0.36, 1);
}

/* Dark theme — inspired by NightLib Obsidian GlassSurfacePreset + Ocean Sky */
html[data-theme="dark"] {
  color-scheme: dark;
  --bg-page: #0b0d13;
  --bg-page-alt: #11141d;
  --bg-sidebar-top: #0d0f16;
  --bg-sidebar-bot: #090a0f;
  --bg-header: rgba(13, 16, 24, 0.82);
  --bg-surface: rgba(20, 24, 35, 0.72);
  --bg-surface-solid: #141823;
  --bg-surface-hover: rgba(31, 38, 56, 0.72);
  --bg-code: #0a0d14;
  --bg-code-header: #10141f;
  --bg-inline-code: rgba(59, 130, 246, 0.12);
  --bg-kbd: #1a2030;
  --bg-modal-backdrop: rgba(5, 7, 12, 0.74);

  --border-subtle: rgba(255, 255, 255, 0.075);
  --border-strong: rgba(255, 255, 255, 0.14);
  --border-accent: rgba(59, 130, 246, 0.42);

  --text-strong: #f1f5ff;
  --text-body: #cbd5e1;
  --text-muted: #8b95a8;
  --text-faint: #5b657a;
  --text-inline-code: #93c5fd;

  --accent: #3b82f6;
  --accent-2: #22d3ee;
  --accent-soft: rgba(59, 130, 246, 0.14);
  --accent-glow: rgba(59, 130, 246, 0.24);

  --hint-info-bg: rgba(59, 130, 246, 0.10);
  --hint-info-bd: rgba(59, 130, 246, 0.36);
  --hint-info-fg: #60a5fa;

  --hint-tip-bg: rgba(46, 216, 154, 0.09);
  --hint-tip-bd: rgba(46, 216, 154, 0.35);
  --hint-tip-fg: #2ed89a;

  --hint-warn-bg: rgba(245, 158, 11, 0.10);
  --hint-warn-bd: rgba(245, 158, 11, 0.38);
  --hint-warn-fg: #fbbf24;

  --hint-danger-bg: rgba(255, 100, 112, 0.10);
  --hint-danger-bd: rgba(255, 100, 112, 0.40);
  --hint-danger-fg: #ff6470;

  --shadow-card: 0 8px 30px rgba(0, 0, 0, 0.35);
  --shadow-modal: 0 24px 80px rgba(0, 0, 0, 0.65), 0 0 0 1px rgba(255, 255, 255, 0.08);

  /* Syntax tokens (Dark) */
  --tok-comment: #62728c;
  --tok-kw: #c084fc;
  --tok-type: #38bdf8;
  --tok-fn: #60a5fa;
  --tok-str: #34d399;
  --tok-num: #fbbf24;
  --tok-ann: #f472b6;
  --tok-key: #7dd3fc;
  --tok-op: #94a3b8;
  --tok-add: #2ed89a;
  --tok-del: #ff6470;
}

/* Light theme — clean GitBook daylight aesthetic */
html[data-theme="light"] {
  color-scheme: light;
  --bg-page: #ffffff;
  --bg-page-alt: #f8fafc;
  --bg-sidebar-top: #f8fafc;
  --bg-sidebar-bot: #f3f6fb;
  --bg-header: rgba(255, 255, 255, 0.88);
  --bg-surface: rgba(248, 250, 252, 0.9);
  --bg-surface-solid: #ffffff;
  --bg-surface-hover: #eef2f8;
  --bg-code: #f6f8fc;
  --bg-code-header: #edf1f8;
  --bg-inline-code: rgba(37, 99, 235, 0.08);
  --bg-kbd: #f1f5f9;
  --bg-modal-backdrop: rgba(15, 23, 42, 0.42);

  --border-subtle: #e2e8f0;
  --border-strong: #cbd5e1;
  --border-accent: rgba(37, 99, 235, 0.38);

  --text-strong: #0f172a;
  --text-body: #334155;
  --text-muted: #64748b;
  --text-faint: #94a3b8;
  --text-inline-code: #1d4ed8;

  --accent: #2563eb;
  --accent-2: #0891b2;
  --accent-soft: rgba(37, 99, 235, 0.10);
  --accent-glow: rgba(37, 99, 235, 0.18);

  --hint-info-bg: #eff6ff;
  --hint-info-bd: #93c5fd;
  --hint-info-fg: #1d4ed8;

  --hint-tip-bg: #ecfdf5;
  --hint-tip-bd: #6ee7b7;
  --hint-tip-fg: #047857;

  --hint-warn-bg: #fffbeb;
  --hint-warn-bd: #fcd34d;
  --hint-warn-fg: #b45309;

  --hint-danger-bg: #fef2f2;
  --hint-danger-bd: #fca5a5;
  --hint-danger-fg: #b91c1c;

  --shadow-card: 0 4px 16px rgba(15, 23, 42, 0.06);
  --shadow-modal: 0 24px 70px rgba(15, 23, 42, 0.22), 0 0 0 1px rgba(15, 23, 42, 0.08);

  /* Syntax tokens (Light) */
  --tok-comment: #6b7280;
  --tok-kw: #7c3aed;
  --tok-type: #0369a1;
  --tok-fn: #1d4ed8;
  --tok-str: #047857;
  --tok-num: #b45309;
  --tok-ann: #be185d;
  --tok-key: #0e7490;
  --tok-op: #475569;
  --tok-add: #047857;
  --tok-del: #b91c1c;
}

*, *::before, *::after { box-sizing: border-box; }
html { scroll-behavior: smooth; }
body {
  margin: 0;
  font-family: var(--font-sans);
  font-size: 15px;
  line-height: 1.7;
  background: var(--bg-page);
  color: var(--text-body);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  overflow-x: hidden;
}

html[data-theme="dark"] body::before {
  content: "";
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  background:
    radial-gradient(640px 380px at 14% -4%, rgba(59, 130, 246, 0.085), transparent 70%),
    radial-gradient(520px 320px at 88% 4%, rgba(34, 211, 238, 0.055), transparent 72%);
}

a { color: var(--accent); text-decoration: none; }
a:hover { text-decoration: underline; }
button { font: inherit; color: inherit; }

/* Custom subtle scrollbars */
::-webkit-scrollbar { width: 7px; height: 7px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb { background: var(--border-strong); border-radius: 99px; }
::-webkit-scrollbar-thumb:hover { background: var(--text-faint); }

/* ==========================================================================
   Top Navigation Header
   ========================================================================== */
.topbar {
  position: fixed;
  top: 0; left: 0; right: 0;
  height: var(--header-h);
  z-index: 60;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 0 20px;
  background: var(--bg-header);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-bottom: 1px solid var(--border-subtle);
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  flex-shrink: 0;
}

.menu-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--border-subtle);
  background: transparent;
  cursor: pointer;
  color: var(--text-strong);
}
.menu-btn:hover { background: var(--bg-surface-hover); }

.brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--text-strong);
  font-weight: 700;
  font-size: 16px;
  letter-spacing: -0.02em;
  text-decoration: none !important;
  padding: 4px 6px 4px 2px;
  border-radius: var(--radius-sm);
}

.brand-mark {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #3b82f6 0%, #22d3ee 100%);
  color: #ffffff;
  box-shadow: 0 4px 16px var(--accent-glow);
  flex-shrink: 0;
}

.brand-badge {
  font-size: 11px;
  font-weight: 600;
  color: var(--accent);
  background: var(--accent-soft);
  border: 1px solid var(--border-accent);
  padding: 1px 7px;
  border-radius: 999px;
  letter-spacing: 0.01em;
  white-space: nowrap;
}

.section-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-left: 12px;
  overflow-x: auto;
  scrollbar-width: none;
}
.section-tabs::-webkit-scrollbar { display: none; }

.section-tab {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 13px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-muted);
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  transition: background 140ms var(--ease), color 140ms var(--ease), border-color 140ms var(--ease);
}
.section-tab:hover {
  color: var(--text-strong);
  background: var(--bg-surface-hover);
}
.section-tab.active {
  color: var(--text-strong);
  background: var(--accent-soft);
  border-color: var(--border-accent);
  font-weight: 600;
}
.section-tab svg { width: 15px; height: 15px; opacity: 0.85; flex-shrink: 0; }
.section-tab.active svg { color: var(--accent); opacity: 1; }

.topbar-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.search-trigger {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  height: 36px;
  min-width: 220px;
  padding: 0 10px 0 12px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  background: var(--bg-surface);
  color: var(--text-muted);
  font-size: 13px;
  cursor: pointer;
  transition: border-color 140ms var(--ease), background 140ms var(--ease), box-shadow 140ms var(--ease);
}
.search-trigger:hover {
  border-color: var(--border-strong);
  background: var(--bg-surface-hover);
  color: var(--text-strong);
}
.search-trigger svg { width: 15px; height: 15px; flex-shrink: 0; }
.search-trigger-label { flex: 1; text-align: left; }
.kbd {
  font-family: var(--font-mono);
  font-size: 11px;
  line-height: 1;
  padding: 4px 6px;
  border-radius: 5px;
  border: 1px solid var(--border-strong);
  background: var(--bg-kbd);
  color: var(--text-muted);
}

.icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  background: var(--bg-surface);
  color: var(--text-muted);
  cursor: pointer;
  transition: all 140ms var(--ease);
}
.icon-btn:hover {
  border-color: var(--border-strong);
  background: var(--bg-surface-hover);
  color: var(--text-strong);
}
.icon-btn svg { width: 17px; height: 17px; }

/* ==========================================================================
   3-Column Documentation Shell
   ========================================================================== */
.shell {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: var(--sidebar-w) minmax(0, 1fr) var(--toc-w);
  padding-top: var(--header-h);
  min-height: 100vh;
}

/* Left Sidebar */
.sidebar {
  position: sticky;
  top: var(--header-h);
  height: calc(100vh - var(--header-h));
  overflow-y: auto;
  padding: 16px 14px 32px;
  background: linear-gradient(180deg, var(--bg-sidebar-top) 0%, var(--bg-sidebar-bot) 100%);
  border-right: 1px solid var(--border-subtle);
}

.mobile-sections { display: none; margin-bottom: 14px; padding-bottom: 12px; border-bottom: 1px solid var(--border-subtle); }

.space-switcher-wrap {
  margin-bottom: 16px;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--border-subtle);
}
.space-switcher-label {
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--text-faint);
  padding: 0 8px 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.space-pills {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.space-pill {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  padding: 8px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
  transition: all 140ms var(--ease);
}
.space-pill:hover {
  background: var(--bg-surface-hover);
  color: var(--text-strong);
}
.space-pill.active {
  background: var(--accent-soft);
  border-color: var(--border-accent);
  color: var(--text-strong);
  font-weight: 600;
}
.space-pill-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--border-strong);
  flex-shrink: 0;
}
.space-pill.active .space-pill-dot {
  background: var(--accent);
  box-shadow: 0 0 8px var(--accent);
}
.space-pill-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.space-pill-count {
  font-size: 11px;
  font-family: var(--font-mono);
  color: var(--text-faint);
}

/* Nav Tree */
.nav-tree { list-style: none; margin: 0; padding: 0; }
.nav-group { margin-top: 14px; }
.nav-group:first-child { margin-top: 2px; }
.nav-group-title {
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--text-faint);
  padding: 6px 10px 4px;
}
.nav-list { list-style: none; margin: 0; padding: 0; }
.nav-children {
  list-style: none;
  margin: 2px 0 4px 14px;
  padding: 0 0 0 8px;
  border-left: 1px solid var(--border-subtle);
}
.nav-children.collapsed { display: none; }

.nav-row {
  display: flex;
  align-items: center;
  gap: 2px;
  margin: 1px 0;
}
.nav-link {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: var(--radius-sm);
  color: var(--text-muted);
  font-size: 13.5px;
  line-height: 1.4;
  text-decoration: none !important;
  transition: background 120ms var(--ease), color 120ms var(--ease);
  position: relative;
}
.nav-link:hover {
  background: var(--bg-surface-hover);
  color: var(--text-strong);
}
.nav-link.active {
  background: var(--accent-soft);
  color: var(--accent);
  font-weight: 600;
}
html[data-theme="dark"] .nav-link.active { color: #93c5fd; }
.nav-link.active::before {
  content: "";
  position: absolute;
  left: 0;
  top: 6px;
  bottom: 6px;
  width: 2.5px;
  border-radius: 99px;
  background: var(--accent);
}
.nav-label-item {
  flex: 1;
  padding: 6px 10px;
  color: var(--text-strong);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  border-radius: var(--radius-sm);
}
.nav-label-item:hover { background: var(--bg-surface-hover); }

.nav-toggle {
  width: 24px;
  height: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  background: transparent;
  color: var(--text-faint);
  border-radius: 5px;
  cursor: pointer;
  flex-shrink: 0;
  transition: transform 160ms var(--ease), color 120ms var(--ease);
}
.nav-toggle:hover { color: var(--text-strong); background: var(--bg-surface-hover); }
.nav-toggle svg { width: 14px; height: 14px; }
.nav-toggle.open svg { transform: rotate(90deg); }

/* Center Content Column */
.main-col {
  min-width: 0;
  padding: 32px clamp(20px, 4.5vw, 56px) 72px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.article-wrap {
  width: 100%;
  max-width: 820px;
}

.breadcrumbs {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--text-muted);
  margin-bottom: 14px;
}
.breadcrumbs a { color: var(--text-muted); }
.breadcrumbs a:hover { color: var(--accent); text-decoration: none; }
.breadcrumbs .crumb-sep { color: var(--text-faint); user-select: none; }
.breadcrumbs .crumb-cur { color: var(--accent); font-weight: 600; }

/* Markdown Typography & Elements */
.markdown-body { color: var(--text-body); font-size: 15.2px; line-height: 1.74; }
.markdown-body > :first-child { margin-top: 0; }

.markdown-body h1 {
  font-size: clamp(1.75rem, 2.8vw, 2.25rem);
  font-weight: 780;
  letter-spacing: -0.03em;
  line-height: 1.2;
  color: var(--text-strong);
  margin: 0 0 12px;
}

.page-lead {
  font-size: 1.06rem;
  line-height: 1.6;
  color: var(--text-muted);
  margin: 0 0 26px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--border-subtle);
}

.markdown-body h2,
.markdown-body h3,
.markdown-body h4,
.markdown-body h5,
.markdown-body h6 {
  color: var(--text-strong);
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.3;
  scroll-margin-top: calc(var(--header-h) + 24px);
  position: relative;
}

.markdown-body h2 {
  font-size: 1.42rem;
  margin: 40px 0 14px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border-subtle);
}
.markdown-body h3 { font-size: 1.16rem; margin: 28px 0 10px; }
.markdown-body h4 { font-size: 1.02rem; margin: 22px 0 8px; }
.markdown-body h5, .markdown-body h6 { font-size: 0.94rem; margin: 18px 0 6px; color: var(--text-muted); }

.heading-anchor {
  margin-left: 8px;
  opacity: 0;
  color: var(--text-faint);
  font-weight: 500;
  text-decoration: none !important;
  transition: opacity 140ms var(--ease), color 140ms var(--ease);
}
.markdown-body h2:hover .heading-anchor,
.markdown-body h3:hover .heading-anchor,
.markdown-body h4:hover .heading-anchor,
.heading-anchor:focus { opacity: 1; color: var(--accent); }

.markdown-body p { margin: 0 0 16px; }
.markdown-body strong { color: var(--text-strong); font-weight: 650; }
.markdown-body hr {
  border: 0;
  border-top: 1px solid var(--border-subtle);
  margin: 30px 0;
}

.markdown-body ul, .markdown-body ol {
  margin: 0 0 16px;
  padding-left: 1.55em;
}
.markdown-body li { margin: 5px 0; }
.markdown-body li > ul, .markdown-body li > ol { margin: 6px 0 4px; }
.markdown-body li.task-item { list-style: none; margin-left: -1.25em; }
.markdown-body li.task-item input { margin-right: 8px; accent-color: var(--accent); }

.markdown-body blockquote {
  margin: 18px 0;
  padding: 12px 18px;
  border-left: 3px solid var(--accent);
  background: var(--bg-surface);
  border-radius: 0 var(--radius-md) var(--radius-md) 0;
  color: var(--text-muted);
}
.markdown-body blockquote > :last-child { margin-bottom: 0; }

.markdown-body code:not(pre code) {
  font-family: var(--font-mono);
  font-size: 0.86em;
  padding: 2px 6px;
  border-radius: 5px;
  background: var(--bg-inline-code);
  color: var(--text-inline-code);
  border: 1px solid rgba(59, 130, 246, 0.16);
  word-break: break-word;
}

.markdown-body kbd {
  font-family: var(--font-mono);
  font-size: 0.8em;
  padding: 2px 6px;
  border-radius: 5px;
  background: var(--bg-kbd);
  border: 1px solid var(--border-strong);
  color: var(--text-strong);
  box-shadow: 0 1px 0 var(--border-strong);
}

.markdown-body img {
  max-width: 100%;
  height: auto;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
}

.ext-icon {
  display: inline-block;
  width: 12px;
  height: 12px;
  margin-left: 3px;
  vertical-align: -1px;
  opacity: 0.7;
}

/* Tables */
.table-wrap {
  width: 100%;
  overflow-x: auto;
  margin: 20px 0;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-md);
  background: var(--bg-surface);
}
.markdown-body table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13.8px;
  line-height: 1.55;
}
.markdown-body th {
  text-align: left;
  font-weight: 650;
  color: var(--text-strong);
  background: var(--bg-code-header);
  padding: 10px 14px;
  border-bottom: 1px solid var(--border-strong);
  white-space: nowrap;
}
.markdown-body td {
  padding: 9px 14px;
  border-bottom: 1px solid var(--border-subtle);
  vertical-align: top;
}
.markdown-body tbody tr:last-child td { border-bottom: none; }
.markdown-body tbody tr:hover { background: var(--bg-surface-hover); }

/* Code Blocks */
.code-block {
  margin: 20px 0;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  background: var(--bg-code);
  overflow: hidden;
  box-shadow: var(--shadow-card);
}
.code-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 7px 12px 7px 14px;
  background: var(--bg-code-header);
  border-bottom: 1px solid var(--border-subtle);
  font-size: 12px;
}
.code-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.code-lang {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: var(--text-muted);
}
.code-title {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--text-strong);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.copy-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: 6px;
  border: 1px solid var(--border-subtle);
  background: var(--bg-surface);
  color: var(--text-muted);
  font-size: 11.5px;
  font-weight: 500;
  cursor: pointer;
  transition: all 140ms var(--ease);
}
.copy-btn:hover { color: var(--text-strong); border-color: var(--border-strong); }
.copy-btn.copied { color: var(--hint-tip-fg); border-color: var(--hint-tip-bd); }
.copy-btn svg { width: 13px; height: 13px; }

.code-block pre {
  margin: 0;
  padding: 14px 16px;
  overflow-x: auto;
  font-family: var(--font-mono);
  font-size: 13px;
  line-height: 1.62;
  tab-size: 4;
  color: var(--text-strong);
}

/* Syntax Token Colors */
.tok-comment { color: var(--tok-comment); font-style: italic; }
.tok-kw { color: var(--tok-kw); font-weight: 500; }
.tok-type { color: var(--tok-type); }
.tok-fn { color: var(--tok-fn); }
.tok-str { color: var(--tok-str); }
.tok-num { color: var(--tok-num); }
.tok-ann { color: var(--tok-ann); }
.tok-key { color: var(--tok-key); }
.tok-op { color: var(--tok-op); }
.tok-add { color: var(--tok-add); background: rgba(46, 216, 154, 0.10); display: inline-block; width: 100%; }
.tok-del { color: var(--tok-del); background: rgba(255, 100, 112, 0.10); display: inline-block; width: 100%; }

/* GitBook Hints / Callouts */
.hint {
  display: flex;
  gap: 12px;
  margin: 20px 0;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  border: 1px solid var(--hint-info-bd);
  border-left-width: 3.5px;
  background: var(--hint-info-bg);
}
.hint-icon {
  flex-shrink: 0;
  width: 20px;
  height: 20px;
  margin-top: 2px;
  color: var(--hint-info-fg);
}
.hint-body { flex: 1; min-width: 0; font-size: 14.4px; }
.hint-body > :first-child { margin-top: 0; }
.hint-body > :last-child { margin-bottom: 0; }

.hint.hint-tip { border-color: var(--hint-tip-bd); background: var(--hint-tip-bg); }
.hint.hint-tip .hint-icon { color: var(--hint-tip-fg); }
.hint.hint-warning { border-color: var(--hint-warn-bd); background: var(--hint-warn-bg); }
.hint.hint-warning .hint-icon { color: var(--hint-warn-fg); }
.hint.hint-danger { border-color: var(--hint-danger-bd); background: var(--hint-danger-bg); }
.hint.hint-danger .hint-icon { color: var(--hint-danger-fg); }

/* GitBook Tabs */
.gb-tabs {
  margin: 20px 0;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-md);
  background: var(--bg-surface);
  overflow: hidden;
}
.gb-tab-bar {
  display: flex;
  gap: 2px;
  padding: 6px 8px 0;
  background: var(--bg-code-header);
  border-bottom: 1px solid var(--border-subtle);
  overflow-x: auto;
}
.gb-tab-btn {
  padding: 8px 14px;
  border: none;
  border-bottom: 2px solid transparent;
  background: transparent;
  color: var(--text-muted);
  font-size: 13px;
  font-weight: 550;
  cursor: pointer;
  white-space: nowrap;
  transition: all 140ms var(--ease);
}
.gb-tab-btn:hover { color: var(--text-strong); }
.gb-tab-btn.active {
  color: var(--accent);
  border-bottom-color: var(--accent);
}
.gb-tab-panel { display: none; padding: 16px 18px; }
.gb-tab-panel.active { display: block; }
.gb-tab-panel > :first-child { margin-top: 0; }
.gb-tab-panel > :last-child { margin-bottom: 0; }

/* Content-ref card */
.content-ref {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 16px 0;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  background: var(--bg-surface);
  color: var(--text-strong);
  font-weight: 600;
  text-decoration: none !important;
  transition: border-color 140ms var(--ease), transform 140ms var(--ease);
}
.content-ref:hover { border-color: var(--border-accent); transform: translateY(-1px); }

/* Prev / Next Footer Cards */
.pager {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 44px;
  padding-top: 24px;
  border-top: 1px solid var(--border-subtle);
}
.pager-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 18px;
  border-radius: var(--radius-md);
  border: 1px solid var(--border-subtle);
  background: var(--bg-surface);
  text-decoration: none !important;
  transition: border-color 150ms var(--ease), background 150ms var(--ease), transform 150ms var(--ease);
}
.pager-card:hover {
  border-color: var(--border-accent);
  background: var(--bg-surface-hover);
  transform: translateY(-1px);
}
.pager-card.next { text-align: right; align-items: flex-end; grid-column: 2; }
.pager-dir {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11.5px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: var(--text-faint);
}
.pager-title {
  font-size: 14.5px;
  font-weight: 650;
  color: var(--text-strong);
}
.pager-card:hover .pager-title { color: var(--accent); }

.page-footer {
  margin-top: 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: var(--text-faint);
}
.page-footer code {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--text-muted);
}

/* Empty / Missing Space Placeholder */
.empty-state {
  padding: 44px 28px;
  border-radius: var(--radius-lg);
  border: 1px dashed var(--border-strong);
  background: var(--bg-surface);
  text-align: center;
}
.empty-state h2 { margin: 0 0 8px; border: none; padding: 0; font-size: 1.3rem; }
.empty-state p { color: var(--text-muted); margin: 0 auto; max-width: 480px; }

/* ==========================================================================
   Right Sidebar — On This Page TOC
   ========================================================================== */
.toc-col {
  position: sticky;
  top: var(--header-h);
  height: calc(100vh - var(--header-h));
  overflow-y: auto;
  padding: 28px 18px 32px 12px;
}
.toc-title {
  font-size: 11px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--text-faint);
  margin: 0 0 10px 10px;
}
.toc-list {
  list-style: none;
  margin: 0;
  padding: 0;
  border-left: 1px solid var(--border-subtle);
}
.toc-link {
  display: block;
  padding: 5px 8px 5px 12px;
  margin-left: -1px;
  border-left: 2px solid transparent;
  font-size: 12.6px;
  line-height: 1.45;
  color: var(--text-muted);
  text-decoration: none !important;
  transition: color 120ms var(--ease), border-color 120ms var(--ease);
}
.toc-link.depth-3 { padding-left: 24px; font-size: 12.2px; }
.toc-link:hover { color: var(--text-strong); }
.toc-link.active {
  color: var(--accent);
  border-left-color: var(--accent);
  font-weight: 600;
}
html[data-theme="dark"] .toc-link.active { color: #93c5fd; }

/* ==========================================================================
   Search Command Palette Modal
   ========================================================================== */
.search-backdrop {
  position: fixed;
  inset: 0;
  z-index: 120;
  display: none;
  align-items: flex-start;
  justify-content: center;
  padding: 10vh 16px 24px;
  background: var(--bg-modal-backdrop);
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}
.search-backdrop.open { display: flex; }

.search-modal {
  width: 100%;
  max-width: 660px;
  max-height: 76vh;
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-lg);
  background: var(--bg-surface-solid);
  border: 1px solid var(--border-strong);
  box-shadow: var(--shadow-modal);
  overflow: hidden;
}

.search-input-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--border-subtle);
}
.search-input-row svg { width: 18px; height: 18px; color: var(--accent); flex-shrink: 0; }
.search-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  color: var(--text-strong);
  font-size: 15px;
  font-family: var(--font-sans);
}
.search-input::placeholder { color: var(--text-faint); }

.search-filters {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-bottom: 1px solid var(--border-subtle);
  overflow-x: auto;
}
.search-chip {
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid var(--border-subtle);
  background: transparent;
  color: var(--text-muted);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
}
.search-chip.active {
  background: var(--accent-soft);
  border-color: var(--border-accent);
  color: var(--accent);
  font-weight: 600;
}

.search-results {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}
.search-empty {
  padding: 36px 20px;
  text-align: center;
  color: var(--text-muted);
  font-size: 13.5px;
}
.search-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  cursor: pointer;
  text-decoration: none !important;
  color: inherit;
}
.search-item:hover, .search-item.selected {
  background: var(--accent-soft);
  border-color: var(--border-accent);
}
.search-item-crumb {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-faint);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}
.search-item-title {
  font-size: 14px;
  font-weight: 650;
  color: var(--text-strong);
}
.search-item-snippet {
  font-size: 12.5px;
  color: var(--text-muted);
  line-height: 1.45;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.search-item mark {
  background: rgba(59, 130, 246, 0.25);
  color: var(--text-strong);
  padding: 0 2px;
  border-radius: 3px;
}

.search-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 14px;
  border-top: 1px solid var(--border-subtle);
  font-size: 11.5px;
  color: var(--text-faint);
}
.search-keys { display: flex; gap: 12px; align-items: center; }

/* Mobile Drawer Backdrop */
.drawer-backdrop {
  position: fixed;
  inset: 0;
  z-index: 48;
  background: var(--bg-modal-backdrop);
  display: none;
}
.drawer-backdrop.open { display: block; }

/* ==========================================================================
   Responsive Breakpoints
   ========================================================================== */
@media (max-width: 1240px) {
  .shell { grid-template-columns: var(--sidebar-w) minmax(0, 1fr); }
  .toc-col { display: none; }
}

@media (max-width: 960px) {
  .menu-btn { display: inline-flex; }
  .section-tabs { display: none; }
  .search-trigger { min-width: 40px; padding: 0 10px; }
  .search-trigger-label, .search-trigger .kbd { display: none; }
  .shell { grid-template-columns: minmax(0, 1fr); }

  .sidebar {
    position: fixed;
    top: var(--header-h);
    left: 0;
    bottom: 0;
    width: min(84vw, 310px);
    z-index: 55;
    transform: translateX(-105%);
    transition: transform 220ms var(--ease);
    box-shadow: var(--shadow-modal);
  }
  .sidebar.open { transform: translateX(0); }
  .mobile-sections { display: flex; flex-direction: column; gap: 4px; }
  .pager { grid-template-columns: 1fr; }
  .pager-card.next { grid-column: 1; text-align: left; align-items: flex-start; }
}

@media (max-width: 520px) {
  .brand-badge { display: none !important; }
}
</style>
</head>
<body>

<header class="topbar">
  <div class="topbar-left">
    <button class="menu-btn" id="menuBtn" aria-label="Toggle navigation" title="Menu">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>
    </button>
    <a class="brand" id="brandHome" href="#/">
      <span class="brand-mark" aria-hidden="true">
        <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
      </span>
      <span id="siteTitleText">__SITE_TITLE__</span>
      <span class="brand-badge" id="versionBadge" style="display:none"></span>
    </a>
  </div>

  <nav class="section-tabs" id="sectionTabs" aria-label="Documentation sections"></nav>

  <div class="topbar-right">
    <button class="search-trigger" id="searchTrigger" aria-label="Search documentation">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
      <span class="search-trigger-label">Search docs...</span>
      <span class="kbd">Ctrl K</span>
    </button>
    <button class="icon-btn" id="themeToggle" aria-label="Toggle color theme" title="Toggle dark / light mode"></button>
  </div>
</header>

<div class="drawer-backdrop" id="drawerBackdrop"></div>

<div class="shell">
  <aside class="sidebar" id="sidebar" aria-label="Space navigation">
    <div class="mobile-sections" id="mobileSections"></div>
    <div class="space-switcher-wrap" id="spaceSwitcherWrap"></div>
    <nav id="navTree" aria-label="Pages"></nav>
  </aside>

  <main class="main-col">
    <div class="article-wrap">
      <nav class="breadcrumbs" id="breadcrumbs" aria-label="Breadcrumb"></nav>
      <article class="markdown-body" id="articleBody"></article>
      <nav class="pager" id="pager" aria-label="Page pagination"></nav>
      <footer class="page-footer" id="pageFooter"></footer>
    </div>
  </main>

  <aside class="toc-col" id="tocCol" aria-label="On this page">
    <div class="toc-title">On this page</div>
    <ul class="toc-list" id="tocList"></ul>
  </aside>
</div>

<!-- Search Modal -->
<div class="search-backdrop" id="searchBackdrop" role="dialog" aria-modal="true" aria-label="Search documentation">
  <div class="search-modal">
    <div class="search-input-row">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
      <input class="search-input" id="searchInput" type="text" placeholder="Search classes, methods, guides, recipes..." autocomplete="off" spellcheck="false">
      <span class="kbd">ESC</span>
    </div>
    <div class="search-filters" id="searchFilters"></div>
    <div class="search-results" id="searchResults"></div>
    <div class="search-footer">
      <div class="search-keys">
        <span><span class="kbd">&uarr;&darr;</span> Navigate</span>
        <span><span class="kbd">&crarr;</span> Open</span>
      </div>
      <span id="searchCount"></span>
    </div>
  </div>
</div>

<script id="nightlib-docs-data" type="application/json">__DOCS_JSON__</script>
<script>
(function () {
  "use strict";

  const DATA = JSON.parse(document.getElementById("nightlib-docs-data").textContent);

  /* ========================================================================
     Inline SVG Icon Registry (zero external icon fonts)
     ======================================================================== */
  const ICONS = {
    "book-open": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/><path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/></svg>',
    "code": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>',
    "sparkles": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9L12 3z"/><path d="M19 3v4M21 5h-4M5 17v4M7 19H3"/></svg>',
    "sun": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="5"/><line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/><line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/></svg>',
    "moon": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>',
    "chevron": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>',
    "copy": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>',
    "check": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>',
    "ext": '<svg class="ext-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>',
    "info": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>',
    "tip": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18h6"/><path d="M10 22h4"/><path d="M12 2a7 7 0 0 0-4 12.7c.6.5 1 1.2 1 2.3h6c0-1.1.4-1.8 1-2.3A7 7 0 0 0 12 2z"/></svg>',
    "warning": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>',
    "danger": '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="7.86 2 16.14 2 22 7.86 22 16.14 16.14 22 7.86 22 2 16.14 2 7.86 7.86 2"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>',
    "arrow-left": '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/></svg>',
    "arrow-right": '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>'
  };
  function getIcon(name) { return ICONS[name] || ICONS["book-open"]; }

  /* ========================================================================
     Utilities
     ======================================================================== */
  function escapeHtml(s) {
    return String(s)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function slugifyHeading(text, seen) {
    let plain = text
      .replace(/`([^`]+)`/g, "$1")
      .replace(/!\[([^\]]*)\]\([^)]*\)/g, "$1")
      .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
      .replace(/[*_~]/g, "")
      .replace(/<[^>]+>/g, "");
    let slug = plain.trim().toLowerCase()
      .replace(/[^\w\s-]/g, "")
      .replace(/[\s_]+/g, "-")
      .replace(/-{2,}/g, "-")
      .replace(/^-+|-+$/g, "") || "section";
    const count = seen[slug] || 0;
    seen[slug] = count + 1;
    return count === 0 ? slug : slug + "-" + count;
  }

  function posixJoinNorm(baseDir, rel) {
    const parts = (baseDir ? baseDir + "/" + rel : rel).replace(/\\/g, "/").split("/");
    const out = [];
    for (const part of parts) {
      if (!part || part === ".") continue;
      if (part === "..") { if (out.length) out.pop(); }
      else out.push(part);
    }
    return out.join("/");
  }

  /* ========================================================================
     Single-Pass Syntax Highlighter (Zero-Dependency, Never Corrupts HTML)
     ======================================================================== */
  const JAVA_KW = new Set([
    "abstract","assert","boolean","break","byte","case","catch","char","class","const",
    "continue","default","do","double","else","enum","extends","final","finally","float",
    "for","goto","if","implements","import","instanceof","int","interface","long","native",
    "new","package","private","protected","public","return","short","static","strictfp",
    "super","switch","synchronized","this","throw","throws","transient","try","void",
    "volatile","while","record","sealed","non-sealed","permits","var","yield","when",
    "true","false","null"
  ]);
  const GROOVY_KW = new Set([
    "plugins","dependencies","repositories","loom","base","java","publishing","tasks",
    "minecraft","implementation","api","include","compileOnly","runtimeOnly",
    "maven","mavenCentral","mavenLocal","id","version","group","sourceCompatibility",
    "targetCompatibility","def","val","var","if","else","for","in","return","true","false","null"
  ]);
  const BASH_KW = new Set([
    "if","then","else","elif","fi","for","do","done","while","case","esac","in","export",
    "local","return","cd","ls","cat","echo","mkdir","rm","cp","mv","git","python","python3",
    "java","gradle","gradlew","./gradlew","curl","chmod","Set-Location","Get-ChildItem"
  ]);

  function highlightCode(code, langRaw) {
    const lang = (langRaw || "").toLowerCase().trim();
    if (!lang || lang === "text" || lang === "plain" || lang === "txt" || lang === "ascii" || lang === "mermaid") {
      return escapeHtml(code);
    }

    if (lang === "diff") {
      return code.split("\n").map(line => {
        const esc = escapeHtml(line);
        if (line.startsWith("+") && !line.startsWith("+++")) return '<span class="tok-add">' + esc + "</span>";
        if (line.startsWith("-") && !line.startsWith("---")) return '<span class="tok-del">' + esc + "</span>";
        if (line.startsWith("@@")) return '<span class="tok-kw">' + esc + "</span>";
        return esc;
      }).join("\n");
    }

    if (lang === "json" || lang === "jsonc" || lang === "json5") {
      const re = /(\/\/[^\n]*|\/\*[\s\S]*?\*\/)|("(?:\\.|[^"\\])*")(\s*:)?|\b(true|false|null)\b|(-?\b\d+(?:\.\d+)?(?:[eE][+-]?\d+)?\b)/g;
      return tokenizePass(code, re, (m) => {
        if (m[1]) return '<span class="tok-comment">' + escapeHtml(m[1]) + "</span>";
        if (m[2]) {
          if (m[3]) return '<span class="tok-key">' + escapeHtml(m[2]) + "</span>" + escapeHtml(m[3]);
          return '<span class="tok-str">' + escapeHtml(m[2]) + "</span>";
        }
        if (m[4]) return '<span class="tok-kw">' + escapeHtml(m[4]) + "</span>";
        if (m[5]) return '<span class="tok-num">' + escapeHtml(m[5]) + "</span>";
        return escapeHtml(m[0]);
      });
    }

    if (lang === "yaml" || lang === "yml") {
      return code.split("\n").map(line => {
        const re = /(#[^\n]*)|^(\s*(?:-\s+)?)([A-Za-z0-9_$.-]+)(\s*:)|("(?:\\.|[^"\\])*"|'(?:''|[^'])*')|\b(true|false|null)\b|(\b\d+(?:\.\d+)?\b)/g;
        return tokenizePass(line, re, (m) => {
          if (m[1]) return '<span class="tok-comment">' + escapeHtml(m[1]) + "</span>";
          if (m[3]) return escapeHtml(m[2] || "") + '<span class="tok-key">' + escapeHtml(m[3]) + "</span>" + escapeHtml(m[4]);
          if (m[5]) return '<span class="tok-str">' + escapeHtml(m[5]) + "</span>";
          if (m[6]) return '<span class="tok-kw">' + escapeHtml(m[6]) + "</span>";
          if (m[7]) return '<span class="tok-num">' + escapeHtml(m[7]) + "</span>";
          return escapeHtml(m[0]);
        });
      }).join("\n");
    }

    if (lang === "xml" || lang === "html") {
      const re = /(<!--[\s\S]*?-->)|(<\/?[A-Za-z0-9:_-]+)|(\s[A-Za-z0-9:_-]+)(=)("[^"]*"|'[^']*')|(\/?>)/g;
      return tokenizePass(code, re, (m) => {
        if (m[1]) return '<span class="tok-comment">' + escapeHtml(m[1]) + "</span>";
        if (m[2]) return '<span class="tok-kw">' + escapeHtml(m[2]) + "</span>";
        if (m[3]) return '<span class="tok-key">' + escapeHtml(m[3]) + "</span>" + escapeHtml(m[4]) + '<span class="tok-str">' + escapeHtml(m[5]) + "</span>";
        if (m[6]) return '<span class="tok-kw">' + escapeHtml(m[6]) + "</span>";
        return escapeHtml(m[0]);
      });
    }

    if (lang === "bash" || lang === "sh" || lang === "shell" || lang === "zsh" || lang === "powershell" || lang === "ps1" || lang === "console") {
      const re = /(#[^\n]*)|("(?:\\.|[^"\\])*"|'[^']*')|(\$[A-Za-z_][A-Za-z0-9_]*|\$\{[^}]+\})|(\s--?[A-Za-z0-9_-]+)|(\b[A-Za-z./_-][A-Za-z0-9./_-]*\b)/g;
      return tokenizePass(code, re, (m) => {
        if (m[1]) return '<span class="tok-comment">' + escapeHtml(m[1]) + "</span>";
        if (m[2]) return '<span class="tok-str">' + escapeHtml(m[2]) + "</span>";
        if (m[3]) return '<span class="tok-type">' + escapeHtml(m[3]) + "</span>";
        if (m[4]) return '<span class="tok-ann">' + escapeHtml(m[4]) + "</span>";
        if (m[5] && BASH_KW.has(m[5])) return '<span class="tok-kw">' + escapeHtml(m[5]) + "</span>";
        return escapeHtml(m[0]);
      });
    }

    // Java, Groovy/Gradle, Kotlin, JS/TS default C-like highlighter
    const isGroovy = lang === "groovy" || lang === "gradle" || lang === "kotlin" || lang === "kts";
    const kwSet = isGroovy ? GROOVY_KW : JAVA_KW;
    const re = /(\/\/[^\n]*|\/\*[\s\S]*?\*\/)|("{3}[\s\S]*?"{3}|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|(@[A-Za-z_][A-Za-z0-9_]*)|(\b0[xX][0-9a-fA-F_]+[lL]?\b|\b\d[\d_]*(?:\.[\d_]+)?(?:[eE][+-]?\d+)?[fFdDlL]?\b)|(\b[A-Za-z_][A-Za-z0-9_]*\b)(\s*\()?/g;
    return tokenizePass(code, re, (m) => {
      if (m[1]) return '<span class="tok-comment">' + escapeHtml(m[1]) + "</span>";
      if (m[2]) return '<span class="tok-str">' + escapeHtml(m[2]) + "</span>";
      if (m[3]) return '<span class="tok-ann">' + escapeHtml(m[3]) + "</span>";
      if (m[4]) return '<span class="tok-num">' + escapeHtml(m[4]) + "</span>";
      if (m[5]) {
        const word = m[5];
        const call = m[6] || "";
        if (kwSet.has(word)) return '<span class="tok-kw">' + escapeHtml(word) + "</span>" + escapeHtml(call);
        if (/^[A-Z][A-Za-z0-9_]*$/.test(word)) return '<span class="tok-type">' + escapeHtml(word) + "</span>" + escapeHtml(call);
        if (call) return '<span class="tok-fn">' + escapeHtml(word) + "</span>" + escapeHtml(call);
        return escapeHtml(word);
      }
      return escapeHtml(m[0]);
    });
  }

  function tokenizePass(input, regex, formatter) {
    let out = "";
    let last = 0;
    let m;
    while ((m = regex.exec(input)) !== null) {
      if (m.index > last) out += escapeHtml(input.slice(last, m.index));
      out += formatter(m);
      last = regex.lastIndex;
      if (m[0].length === 0) regex.lastIndex++;
    }
    if (last < input.length) out += escapeHtml(input.slice(last));
    return out;
  }

  /* ========================================================================
     Markdown + GitBook Renderer (100% Offline, Seek-Free, Pure JS)
     ======================================================================== */
  function resolveHref(rawHref, ctx) {
    const href = (rawHref || "").trim();
    if (!href) return { href: "#", external: false };
    if (/^(https?:|mailto:|tel:)/i.test(href)) {
      return { href, external: true };
    }
    if (href.startsWith("#/")) {
      return { href, external: false };
    }
    if (href.startsWith("#")) {
      const anchor = href.slice(1);
      return { href: ctx.currentRoute + "#" + anchor, external: false };
    }
    const [pathPart, anchorPart] = href.split("#");
    const cleanPath = pathPart.split("?")[0];
    if (cleanPath.toLowerCase().endsWith(".md") || cleanPath.endsWith("/") || !cleanPath.includes(".")) {
      let target = cleanPath;
      if (target.endsWith("/")) target += "README.md";
      else if (!target.toLowerCase().endsWith(".md")) target += ".md";
      const baseDir = ctx.repoPath.includes("/") ? ctx.repoPath.slice(0, ctx.repoPath.lastIndexOf("/")) : "";
      const resolved = target.startsWith("/")
        ? target.replace(/^\/+/, "")
        : posixJoinNorm(baseDir, target);
      const route = DATA.fileToRoute[resolved] || DATA.fileToRoute[resolved.toLowerCase()];
      if (route) {
        return { href: anchorPart ? route + "#" + anchorPart : route, external: false };
      }
    }
    return { href, external: false };
  }

  function renderInline(text, ctx) {
    // Protect inline code spans first so underscores/brackets inside code stay verbatim
    const tokens = [];
    const stash = (html) => {
      const id = "\x00T" + tokens.length + "\x00";
      tokens.push(html);
      return id;
    };

    let s = String(text);

    // Backslash escapes (outside code spans) -> handle inline code first
    s = s.replace(/(``+)([\s\S]*?)\1|`([^`\n]+)`/g, (_, _d, dbl, sgl) => {
      const content = dbl !== undefined ? dbl.trim() : sgl;
      return stash("<code>" + escapeHtml(content) + "</code>");
    });

    // Safe inline HTML tags (<kbd>, <br>, <sup>, <sub>)
    s = s.replace(/<br\s*\/?>/gi, () => stash("<br>"));
    s = s.replace(/<(kbd|sup|sub)>([\s\S]*?)<\/\1>/gi, (_, tag, inner) =>
      stash("<" + tag.toLowerCase() + ">" + escapeHtml(inner) + "</" + tag.toLowerCase() + ">")
    );

    // Escaped characters
    s = s.replace(/\\([\\`*_{}[\]()#+\-.!|>~])/g, (_, ch) => stash(escapeHtml(ch)));

    // Images ![alt](src)
    s = s.replace(/!\[([^\]]*)\]\(([^)\s]+)(?:\s+"([^"]*)")?\)/g, (_, alt, src, title) => {
      const tAttr = title ? ' title="' + escapeHtml(title) + '"' : "";
      return stash('<img src="' + escapeHtml(src) + '" alt="' + escapeHtml(alt) + '"' + tAttr + ">");
    });

    // Links [label](href "title")
    s = s.replace(/\[([^\]]+)\]\(([^)\s]+)(?:\s+"([^"]*)")?\)/g, (_, label, rawHref, title) => {
      const resolved = resolveHref(rawHref, ctx);
      const inner = renderInlineSimple(label, tokens);
      const tAttr = title ? ' title="' + escapeHtml(title) + '"' : "";
      if (resolved.external) {
        return stash(
          '<a href="' + escapeHtml(resolved.href) + '"' + tAttr + ' target="_blank" rel="noopener noreferrer">' +
          inner + ICONS.ext + "</a>"
        );
      }
      return stash('<a href="' + escapeHtml(resolved.href) + '"' + tAttr + ">" + inner + "</a>");
    });

    // Autolinks <https://...>
    s = s.replace(/<(https?:\/\/[^>\s]+)>/g, (_, url) =>
      stash('<a href="' + escapeHtml(url) + '" target="_blank" rel="noopener noreferrer">' + escapeHtml(url) + ICONS.ext + "</a>")
    );

    s = escapeHtml(s);
    s = applyEmphasis(s);

    // Restore stashed tokens (may be nested one level inside link labels)
    let guard = 0;
    while (s.includes("\x00T") && guard++ < 5) {
      s = s.replace(/\x00T(\d+)\x00/g, (_, i) => tokens[Number(i)]);
    }
    return s;
  }

  function renderInlineSimple(label, tokens) {
    let s = escapeHtml(label);
    s = applyEmphasis(s);
    return s.replace(/\x00T(\d+)\x00/g, (_, i) => tokens[Number(i)]);
  }

  function applyEmphasis(s) {
    // Bold + italic
    s = s.replace(/\*\*\*([^*]+)\*\*\*/g, "<strong><em>$1</em></strong>");
    // Bold
    s = s.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
    s = s.replace(/(^|[^\w])__([^_]+)__(?=$|[^\w])/g, "$1<strong>$2</strong>");
    // Italic (protect snake_case identifiers!)
    s = s.replace(/\*([^*\n]+)\*/g, "<em>$1</em>");
    s = s.replace(/(^|[^\w])_([^_\n]+)_(?=$|[^\w])/g, "$1<em>$2</em>");
    // Strikethrough
    s = s.replace(/~~([^~]+)~~/g, "<del>$1</del>");
    return s;
  }

  function splitTableRow(line) {
    let trimmed = line.trim();
    if (trimmed.startsWith("|")) trimmed = trimmed.slice(1);
    if (trimmed.endsWith("|") && !trimmed.endsWith("\\|")) trimmed = trimmed.slice(0, -1);
    const cells = [];
    let cur = "";
    let inCode = false;
    for (let i = 0; i < trimmed.length; i++) {
      const ch = trimmed[i];
      if (ch === "\\" && trimmed[i + 1] === "|") {
        cur += "|";
        i++;
        continue;
      }
      if (ch === "`") {
        inCode = !inCode;
        cur += ch;
        continue;
      }
      if (ch === "|" && !inCode) {
        cells.push(cur.trim());
        cur = "";
        continue;
      }
      cur += ch;
    }
    cells.push(cur.trim());
    return cells;
  }

  function isTableDelimiter(line) {
    const t = line.trim();
    if (!t.includes("-")) return false;
    const cells = splitTableRow(t);
    return cells.length > 0 && cells.every(c => /^:?-{3,}:?$/.test(c.trim()));
  }

  function parseTableAlignments(line) {
    return splitTableRow(line).map(c => {
      const s = c.trim();
      if (s.startsWith(":") && s.endsWith(":")) return "center";
      if (s.endsWith(":")) return "right";
      return "left";
    });
  }

  function renderCodeBlock(code, langRaw, title) {
    const lang = (langRaw || "").trim();
    const displayLang = lang || "text";
    const highlighted = highlightCode(code, lang);
    const titleHtml = title ? '<span class="code-title">' + escapeHtml(title) + "</span>" : "";
    return (
      '<div class="code-block">' +
        '<div class="code-header">' +
          '<div class="code-meta">' +
            '<span class="code-lang">' + escapeHtml(displayLang) + "</span>" +
            titleHtml +
          "</div>" +
          '<button class="copy-btn" type="button" data-copy-code>' +
            ICONS.copy + "<span>Copy</span>" +
          "</button>" +
        "</div>" +
        "<pre><code>" + highlighted + "</code></pre>" +
      "</div>"
    );
  }

  function renderMarkdown(mdText, ctx) {
    // Defensive strip of leading frontmatter
    const stripped = mdText.replace(/^\uFEFF?---[ \t]*\r?\n[\s\S]*?\r?\n---[ \t]*(?:\r?\n|$)/, "");
    const lines = stripped.replace(/\r\n/g, "\n").split("\n");

    const seenSlugs = ctx.seenSlugs || (ctx.seenSlugs = {});
    const toc = ctx.toc || (ctx.toc = []);
    let out = [];
    let i = 0;
    const n = lines.length;

    const isBlockStart = (idx) => {
      if (idx >= n) return true;
      const l = lines[idx];
      if (!l.trim()) return true;
      if (/^[ \t]{0,3}(`{3,}|~{3,})/.test(l)) return true;
      if (/^#{1,6}[ \t]+/.test(l)) return true;
      if (/^[ \t]{0,3}(?:[-*_][ \t]*){3,}$/.test(l)) return true;
      if (/^[ \t]*>/.test(l)) return true;
      if (/^[ \t]*(?:[*+-]|\d+[.)])[ \t]+/.test(l)) return true;
      if (/^[ \t]*\{%\s*(?:hint|tabs|code|content-ref)\b/.test(l)) return true;
      if (l.includes("|") && idx + 1 < n && isTableDelimiter(lines[idx + 1])) return true;
      return false;
    };

    while (i < n) {
      const line = lines[i];
      const trimmed = line.trim();

      if (!trimmed) { i++; continue; }

      // 1. GitBook {% hint style="..." %} ... {% endhint %}
      const hintOpen = trimmed.match(/^\{%\s*hint(?:\s+style=["']?([a-zA-Z]+)["']?)?\s*%\}(.*)$/);
      if (hintOpen) {
        let style = (hintOpen[1] || "info").toLowerCase();
        if (style === "success") style = "tip";
        if (!["info", "tip", "warning", "danger"].includes(style)) style = "info";
        const innerLines = [];
        let rest = hintOpen[2] || "";
        const sameLineEnd = rest.match(/^(.*?)\{%\s*endhint\s*%\}/);
        if (sameLineEnd) {
          innerLines.push(sameLineEnd[1]);
          i++;
        } else {
          if (rest.trim()) innerLines.push(rest);
          i++;
          while (i < n && !/\{%\s*endhint\s*%\}/.test(lines[i])) {
            innerLines.push(lines[i]);
            i++;
          }
          if (i < n) {
            const beforeEnd = lines[i].split(/\{%\s*endhint\s*%\}/)[0];
            if (beforeEnd.trim()) innerLines.push(beforeEnd);
            i++;
          }
        }
        const innerHtml = renderMarkdown(innerLines.join("\n"), { ...ctx, isSubBlock: true });
        out.push(
          '<div class="hint hint-' + style + '">' +
            '<div class="hint-icon">' + getIcon(style) + "</div>" +
            '<div class="hint-body">' + innerHtml + "</div>" +
          "</div>"
        );
        continue;
      }

      // 2. GitBook {% tabs %} ... {% endtabs %}
      if (/^\{%\s*tabs\s*%\}$/.test(trimmed)) {
        i++;
        const tabs = [];
        let curTab = null;
        let depth = 1;
        while (i < n && depth > 0) {
          const t = lines[i].trim();
          if (/^\{%\s*tabs\s*%\}$/.test(t)) { depth++; i++; continue; }
          if (/^\{%\s*endtabs\s*%\}$/.test(t)) { depth--; i++; continue; }
          const tabOpen = t.match(/^\{%\s*tab\s+title=["']([^"']+)["']\s*%\}$/);
          if (tabOpen && depth === 1) {
            curTab = { title: tabOpen[1], lines: [] };
            tabs.push(curTab);
            i++;
            continue;
          }
          if (/^\{%\s*endtab\s*%\}$/.test(t) && depth === 1) {
            curTab = null;
            i++;
            continue;
          }
          if (curTab) curTab.lines.push(lines[i]);
          i++;
        }
        if (tabs.length) {
          const tabId = "tabs-" + Math.random().toString(36).slice(2, 9);
          const btns = tabs.map((tb, idx) =>
            '<button type="button" class="gb-tab-btn' + (idx === 0 ? " active" : "") +
            '" data-tab-group="' + tabId + '" data-tab-idx="' + idx + '">' +
            escapeHtml(tb.title) + "</button>"
          ).join("");
          const panels = tabs.map((tb, idx) =>
            '<div class="gb-tab-panel' + (idx === 0 ? " active" : "") +
            '" data-tab-panel="' + tabId + '" data-tab-idx="' + idx + '">' +
            renderMarkdown(tb.lines.join("\n"), { ...ctx, isSubBlock: true }) +
            "</div>"
          ).join("");
          out.push('<div class="gb-tabs"><div class="gb-tab-bar">' + btns + "</div>" + panels + "</div>");
        }
        continue;
      }

      // 3. GitBook {% code title="..." %} ... {% endcode %}
      const codeWrap = trimmed.match(/^\{%\s*code\b([^%]*)%\}$/);
      if (codeWrap) {
        const titleM = codeWrap[1].match(/title=["']([^"']+)["']/);
        const codeTitle = titleM ? titleM[1] : "";
        i++;
        const buf = [];
        while (i < n && !/^\{%\s*endcode\s*%\}$/.test(lines[i].trim())) {
          buf.push(lines[i]);
          i++;
        }
        if (i < n) i++;
        // If inner is a fenced block, inject title into it
        const innerStr = buf.join("\n").trim();
        const fm = innerStr.match(/^(`{3,}|~{3,})([^\n]*)\n([\s\S]*?)\n\1$/);
        if (fm) {
          const langTok = fm[2].trim().split(/\s+/)[0] || "";
          out.push(renderCodeBlock(fm[3], langTok, codeTitle));
        } else {
          out.push(renderCodeBlock(innerStr, "", codeTitle));
        }
        continue;
      }

      // 4. GitBook {% content-ref url="..." %} ... {% endcontent-ref %}
      const crefOpen = trimmed.match(/^\{%\s*content-ref\s+url=["']([^"']+)["']\s*%\}$/);
      if (crefOpen) {
        const url = crefOpen[1];
        const inner = [];
        i++;
        while (i < n && !/^\{%\s*endcontent-ref\s*%\}$/.test(lines[i].trim())) {
          inner.push(lines[i]);
          i++;
        }
        if (i < n) i++;
        const resolved = resolveHref(url, ctx);
        const labelM = inner.join(" ").match(/\[([^\]]+)\]/);
        const label = labelM ? labelM[1] : url;
        out.push(
          '<a class="content-ref" href="' + escapeHtml(resolved.href) + '">' +
            "<span>" + escapeHtml(label) + "</span>" + ICONS["arrow-right"] +
          "</a>"
        );
        continue;
      }

      // 5. Fenced Code Block
      const fenceM = line.match(/^[ \t]{0,3}(`{3,}|~{3,})(.*)$/);
      if (fenceM) {
        const fence = fenceM[1];
        const info = fenceM[2].trim();
        const lang = (info.split(/\s+/)[0] || "").replace(/^\{|\}$/g, "");
        const titleM = info.match(/title=["']([^"']+)["']/);
        const codeTitle = titleM ? titleM[1] : "";
        i++;
        const codeLines = [];
        const closeRe = new RegExp("^[ \\t]{0,3}" + fence[0] + "{" + fence.length + ",}[ \\t]*$");
        while (i < n && !closeRe.test(lines[i])) {
          codeLines.push(lines[i]);
          i++;
        }
        if (i < n) i++;
        out.push(renderCodeBlock(codeLines.join("\n"), lang, codeTitle));
        continue;
      }

      // 6. ATX Headings (# to ######)
      const hMatch = line.match(/^(#{1,6})[ \t]+(.+?)[ \t]*#*[ \t]*$/);
      if (hMatch) {
        const level = hMatch[1].length;
        const rawTitle = hMatch[2].trim();
        const slug = slugifyHeading(rawTitle, seenSlugs);
        const cleanText = rawTitle
          .replace(/`([^`]+)`/g, "$1")
          .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
          .replace(/[*_~]/g, "");
        if (!ctx.isSubBlock && (level === 2 || level === 3)) {
          toc.push({ level, text: cleanText, id: slug });
        }
        const anchorHtml = level > 1
          ? '<a class="heading-anchor" href="' + escapeHtml(ctx.currentRoute + "#" + slug) + '" aria-label="Link to heading">#</a>'
          : "";
        out.push(
          "<h" + level + ' id="' + escapeHtml(slug) + '">' +
            renderInline(rawTitle, ctx) + anchorHtml +
          "</h" + level + ">"
        );
        // Inject frontmatter description subtitle immediately beneath first H1
        if (level === 1 && !ctx.leadInserted && ctx.description) {
          ctx.leadInserted = true;
          out.push('<p class="page-lead">' + renderInline(ctx.description, ctx) + "</p>");
        }
        i++;
        continue;
      }

      // 7. Horizontal Rule
      if (/^[ \t]{0,3}(?:(?:-[ \t]*){3,}|(?:\*[ \t]*){3,}|(?:_[ \t]*){3,})$/.test(line)) {
        out.push("<hr>");
        i++;
        continue;
      }

      // 8. GFM Table
      if (line.includes("|") && i + 1 < n && isTableDelimiter(lines[i + 1])) {
        const headers = splitTableRow(line);
        const aligns = parseTableAlignments(lines[i + 1]);
        i += 2;
        const rows = [];
        while (i < n && lines[i].trim() && lines[i].includes("|")) {
          if (/^[ \t]*\{%/.test(lines[i])) break;
          rows.push(splitTableRow(lines[i]));
          i++;
        }
        const thead = "<thead><tr>" + headers.map((h, ci) =>
          '<th style="text-align:' + (aligns[ci] || "left") + '">' + renderInline(h, ctx) + "</th>"
        ).join("") + "</tr></thead>";
        const tbody = "<tbody>" + rows.map(r =>
          "<tr>" + headers.map((_, ci) =>
            '<td style="text-align:' + (aligns[ci] || "left") + '">' + renderInline(r[ci] || "", ctx) + "</td>"
          ).join("") + "</tr>"
        ).join("") + "</tbody>";
        out.push('<div class="table-wrap"><table>' + thead + tbody + "</table></div>");
        continue;
      }

      // 9. Blockquotes (and GitHub-style [!NOTE]/[!TIP]/[!WARNING]/[!CAUTION] alerts)
      if (/^[ \t]*>/.test(line)) {
        const bqLines = [];
        while (i < n && /^[ \t]*>/.test(lines[i])) {
          bqLines.push(lines[i].replace(/^[ \t]*>[ \t]?/, ""));
          i++;
        }
        const alertM = bqLines[0] && bqLines[0].trim().match(/^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\]$/i);
        if (alertM) {
          const kindMap = { note: "info", important: "info", tip: "tip", warning: "warning", caution: "danger" };
          const style = kindMap[alertM[1].toLowerCase()] || "info";
          const innerHtml = renderMarkdown(bqLines.slice(1).join("\n"), { ...ctx, isSubBlock: true });
          out.push(
            '<div class="hint hint-' + style + '">' +
              '<div class="hint-icon">' + getIcon(style) + "</div>" +
              '<div class="hint-body">' + innerHtml + "</div>" +
            "</div>"
          );
        } else {
          const innerHtml = renderMarkdown(bqLines.join("\n"), { ...ctx, isSubBlock: true });
          out.push("<blockquote>" + innerHtml + "</blockquote>");
        }
        continue;
      }

      // 10. Ordered & Unordered Nested Lists
      const listStart = line.match(/^([ \t]*)(?:([*+-])|(\d+)[.)])[ \t]+(.*)$/);
      if (listStart) {
        const listResult = parseList(lines, i, ctx);
        out.push(listResult.html);
        i = listResult.nextIndex;
        continue;
      }

      // 11. Paragraph
      const pLines = [line];
      i++;
      while (i < n && !isBlockStart(i)) {
        pLines.push(lines[i]);
        i++;
      }
      out.push("<p>" + renderInline(pLines.join(" ").trim(), ctx) + "</p>");
    }

    return out.join("\n");
  }

  function parseList(lines, startIdx, ctx) {
    const n = lines.length;
    const normIndent = (s) => s.replace(/\t/g, "  ").length;
    const dedentLine = (line, maxCols) => {
      let cols = 0;
      let pos = 0;
      while (pos < line.length && cols < maxCols) {
        if (line[pos] === " ") { cols += 1; pos += 1; }
        else if (line[pos] === "\t") { cols += 2; pos += 1; }
        else break;
      }
      return line.slice(pos);
    };
    const itemRe = /^([ \t]*)(?:([*+-])|(\d+)[.)])[ \t]+(.*)$/;
    const fenceOpenRe = /^[ \t]{0,3}(`{3,}|~{3,})/;
    const first = lines[startIdx].match(itemRe);
    const baseIndent = normIndent(first[1]);
    const isOrdered = Boolean(first[3]);
    const startNum = isOrdered ? Number(first[3]) : 1;
    const tag = isOrdered ? "ol" : "ul";
    const startAttr = isOrdered && startNum !== 1 ? ' start="' + startNum + '"' : "";

    const items = [];
    let i = startIdx;

    while (i < n) {
      const m = lines[i].match(itemRe);
      if (!m) break;
      const ind = normIndent(m[1]);
      if (ind < baseIndent) break;
      if (ind > baseIndent) break;
      const curOrdered = Boolean(m[3]);
      if (curOrdered !== isOrdered) break;

      const contentIndent = Math.max(
        baseIndent + 2,
        normIndent(lines[i].slice(0, lines[i].length - m[4].length))
      );
      let contentLines = [m[4]];
      i++;

      // Gather continuation lines (including indented fenced code blocks) or nested sublists
      const subBlocks = [];
      let inFence = false;
      let fenceChar = "";
      let fenceLen = 0;

      while (i < n) {
        const nxt = lines[i];

        if (inFence) {
          const dedented = dedentLine(nxt, contentIndent);
          contentLines.push(dedented);
          const closeM = dedented.match(/^[ \t]{0,3}(`{3,}|~{3,})[ \t]*$/);
          if (closeM && closeM[1][0] === fenceChar && closeM[1].length >= fenceLen) {
            inFence = false;
          }
          i++;
          continue;
        }

        if (!nxt.trim()) {
          // Check if next non-blank line continues this list or nested list
          let peek = i + 1;
          while (peek < n && !lines[peek].trim()) peek++;
          if (peek >= n) { i++; break; }
          const peekM = lines[peek].match(itemRe);
          if (peekM && normIndent(peekM[1]) === baseIndent && Boolean(peekM[3]) === isOrdered) {
            i = peek;
            break;
          }
          if (peekM && normIndent(peekM[1]) > baseIndent) {
            i = peek;
            continue;
          }
          if (normIndent(lines[peek].match(/^([ \t]*)/)[1]) >= baseIndent + 2) {
            contentLines.push("");
            i++;
            continue;
          }
          break;
        }

        const subM = nxt.match(itemRe);
        if (subM) {
          const subInd = normIndent(subM[1]);
          if (subInd > baseIndent) {
            const subRes = parseList(lines, i, ctx);
            subBlocks.push(subRes.html);
            i = subRes.nextIndex;
            continue;
          }
          break;
        }

        const leadInd = normIndent(nxt.match(/^([ \t]*)/)[1]);
        if (leadInd >= baseIndent + 2) {
          const dedented = dedentLine(nxt, contentIndent);
          contentLines.push(dedented);
          const openM = dedented.match(fenceOpenRe);
          if (openM) {
            inFence = true;
            fenceChar = openM[1][0];
            fenceLen = openM[1].length;
          }
          i++;
          continue;
        }
        break;
      }

      const textJoined = contentLines.join("\n").trim();
      const taskM = textJoined.match(/^\[([ xX])\]\s+([\s\S]*)$/);
      if (taskM) {
        const checked = taskM[1].toLowerCase() === "x" ? " checked" : "";
        items.push(
          '<li class="task-item"><input type="checkbox" disabled' + checked + ">" +
          renderInline(taskM[2], ctx) + subBlocks.join("") + "</li>"
        );
      } else {
        const hasMultiBlock =
          /(?:^|\n)[ \t]*(?:`{3,}|~{3,})/.test(textJoined) ||
          textJoined.includes("\n\n") ||
          /(?:^|\n)[ \t]*\{%\s*(?:hint|tabs|code|content-ref)\b/.test(textJoined);
        const rendered = hasMultiBlock
          ? renderMarkdown(textJoined, { ...ctx, isSubBlock: true })
          : renderInline(textJoined.replace(/\n+/g, " "), ctx);
        items.push("<li>" + rendered + subBlocks.join("") + "</li>");
      }
    }

    return {
      html: "<" + tag + startAttr + ">" + items.join("") + "</" + tag + ">",
      nextIndex: i
    };
  }

  /* ========================================================================
     Routing & App State
     ======================================================================== */
  const state = {
    section: null,
    space: null,
    pageSlug: "",
    anchor: "",
    collapsedKeys: new Set(),
    searchFilter: "all",
    searchSelected: 0,
    searchMatches: []
  };

  function getDefaultSection() {
    return DATA.sections.find(s => s.default) || DATA.sections[0] || null;
  }
  function getDefaultSpace(section) {
    if (!section || !section.spaces.length) return null;
    return section.spaces.find(sp => sp.default) || section.spaces[0];
  }
  function getDefaultPageSlug(space) {
    if (!space) return "";
    if (space.pages[""]) return "";
    if (space.order && space.order.length) return space.order[0];
    const keys = Object.keys(space.pages || {});
    return keys[0] || "";
  }

  function parseHash() {
    const raw = (window.location.hash || "").replace(/^#/, "");
    const [routePart, anchorPart] = raw.split("#");
    const segs = (routePart || "").replace(/^\/+|\/+$/g, "").split("/").filter(Boolean);

    let sec = DATA.sections.find(s => s.path === segs[0]) || getDefaultSection();
    if (!sec) return { sec: null, space: null, slug: "", anchor: "" };

    let space = (segs[1] && sec.spaces.find(sp => sp.path === segs[1])) || getDefaultSpace(sec);
    let slug = segs.length >= 3 ? segs.slice(2).join("/") : getDefaultPageSlug(space);

    if (space && !space.pages[slug]) {
      // Check lowercase fallback or default
      const matchKey = Object.keys(space.pages).find(k => k.toLowerCase() === slug.toLowerCase());
      slug = matchKey !== undefined ? matchKey : getDefaultPageSlug(space);
    }

    return { sec, space, slug, anchor: anchorPart || "" };
  }

  function makeRoute(secPath, spacePath, slug) {
    return slug ? "#/" + secPath + "/" + spacePath + "/" + slug : "#/" + secPath + "/" + spacePath;
  }

  /* ========================================================================
     UI Rendering
     ======================================================================== */
  const elSectionTabs = document.getElementById("sectionTabs");
  const elMobileSections = document.getElementById("mobileSections");
  const elSpaceSwitcher = document.getElementById("spaceSwitcherWrap");
  const elNavTree = document.getElementById("navTree");
  const elBreadcrumbs = document.getElementById("breadcrumbs");
  const elArticle = document.getElementById("articleBody");
  const elPager = document.getElementById("pager");
  const elFooter = document.getElementById("pageFooter");
  const elTocList = document.getElementById("tocList");
  const elTocCol = document.getElementById("tocCol");
  const elSidebar = document.getElementById("sidebar");
  const elDrawerBackdrop = document.getElementById("drawerBackdrop");

  function renderTopHeader() {
    document.getElementById("siteTitleText").textContent = DATA.siteTitle || "NightLib";
    const badge = document.getElementById("versionBadge");
    const badgeParts = [];
    if (DATA.version) badgeParts.push("v" + DATA.version);
    if (DATA.minecraftVersion) badgeParts.push("MC " + DATA.minecraftVersion);
    if (DATA.javaVersion) badgeParts.push("Java " + DATA.javaVersion);
    if (badgeParts.length) {
      badge.textContent = badgeParts.join(" · ");
      badge.style.display = "inline-block";
    }
    const defSec = getDefaultSection();
    const defSp = getDefaultSpace(defSec);
    if (defSec && defSp) {
      document.getElementById("brandHome").href = makeRoute(defSec.path, defSp.path, getDefaultPageSlug(defSp));
    }

    const tabsHtml = DATA.sections.map(sec => {
      const sp = getDefaultSpace(sec);
      const href = sp ? makeRoute(sec.path, sp.path, getDefaultPageSlug(sp)) : "#/";
      const active = state.section && state.section.key === sec.key ? " active" : "";
      return (
        '<a class="section-tab' + active + '" href="' + escapeHtml(href) + '" title="' + escapeHtml(sec.description || sec.title) + '">' +
          getIcon(sec.icon) + "<span>" + escapeHtml(sec.title) + "</span>" +
        "</a>"
      );
    }).join("");
    elSectionTabs.innerHTML = tabsHtml;
    elMobileSections.innerHTML =
      '<div class="space-switcher-label"><span>Sections</span></div>' +
      DATA.sections.map(sec => {
        const sp = getDefaultSpace(sec);
        const href = sp ? makeRoute(sec.path, sp.path, getDefaultPageSlug(sp)) : "#/";
        const active = state.section && state.section.key === sec.key ? " active" : "";
        return '<a class="section-tab' + active + '" href="' + escapeHtml(href) + '">' +
          getIcon(sec.icon) + "<span>" + escapeHtml(sec.title) + "</span></a>";
      }).join("");
  }

  function renderSpaceSwitcher() {
    if (!state.section) { elSpaceSwitcher.innerHTML = ""; return; }
    const spaces = state.section.spaces.filter(sp => !sp.hidden);
    if (spaces.length <= 1) {
      const sp = spaces[0];
      elSpaceSwitcher.innerHTML = sp
        ? '<div class="space-switcher-label"><span>' + escapeHtml(state.section.title) + '</span><span>' + Object.keys(sp.pages).length + ' pages</span></div>' +
          '<div class="space-pill active" style="cursor:default"><span class="space-pill-dot"></span><span class="space-pill-name">' + escapeHtml(sp.title) + "</span></div>"
        : "";
      return;
    }
    elSpaceSwitcher.innerHTML =
      '<div class="space-switcher-label"><span>' + escapeHtml(state.section.title) + " Spaces</span></div>" +
      '<div class="space-pills">' +
      spaces.map(sp => {
        const active = state.space && state.space.key === sp.key ? " active" : "";
        const href = makeRoute(state.section.path, sp.path, getDefaultPageSlug(sp));
        const count = Object.keys(sp.pages).length;
        return (
          '<a class="space-pill' + active + '" href="' + escapeHtml(href) + '" style="text-decoration:none">' +
            '<span class="space-pill-dot"></span>' +
            '<span class="space-pill-name">' + escapeHtml(sp.title) + "</span>" +
            '<span class="space-pill-count">' + count + "</span>" +
          "</a>"
        );
      }).join("") +
      "</div>";
  }

  function containsActiveSlug(nodes, slug) {
    for (const n of nodes || []) {
      if (n.kind === "page" && n.slug === slug) return true;
      if (containsActiveSlug(n.children, slug)) return true;
    }
    return false;
  }

  function renderNavNodes(nodes, pathPrefix) {
    if (!nodes || !nodes.length) return "";
    let html = '<ul class="nav-list">';
    nodes.forEach((node, idx) => {
      const nodeId = pathPrefix + "-" + idx;
      if (node.kind === "group") {
        html += '<li class="nav-group"><div class="nav-group-title">' + escapeHtml(node.title) + "</div>" +
          renderNavNodes(node.children, nodeId) + "</li>";
        return;
      }
      const hasChildren = node.children && node.children.length > 0;
      const activeDescendant = hasChildren && containsActiveSlug(node.children, state.pageSlug);
      const isCollapsed = hasChildren && !activeDescendant && state.collapsedKeys.has(nodeId);
      const toggleBtn = hasChildren
        ? '<button type="button" class="nav-toggle' + (isCollapsed ? "" : " open") + '" data-nav-toggle="' + nodeId + '" aria-label="Toggle group">' + ICONS.chevron + "</button>"
        : "";

      let rowInner = "";
      if (node.kind === "page") {
        const active = node.slug === state.pageSlug ? " active" : "";
        const href = makeRoute(state.section.path, state.space.path, node.slug) + (node.anchor ? "#" + node.anchor : "");
        rowInner = '<a class="nav-link' + active + '" href="' + escapeHtml(href) + '">' + escapeHtml(node.title) + "</a>" + toggleBtn;
      } else if (node.kind === "external") {
        rowInner = '<a class="nav-link" href="' + escapeHtml(node.url) + '" target="_blank" rel="noopener noreferrer">' +
          escapeHtml(node.title) + ICONS.ext + "</a>" + toggleBtn;
      } else {
        rowInner = '<div class="nav-label-item" data-nav-toggle="' + nodeId + '">' + escapeHtml(node.title) + "</div>" + toggleBtn;
      }

      html += "<li><div class=\"nav-row\">" + rowInner + "</div>";
      if (hasChildren) {
        html += '<div class="nav-children' + (isCollapsed ? " collapsed" : "") + '">' +
          renderNavNodes(node.children, nodeId) + "</div>";
      }
      html += "</li>";
    });
    html += "</ul>";
    return html;
  }

  function renderSidebarNav() {
    if (!state.space || !state.space.nav.length) {
      elNavTree.innerHTML = '<div style="padding:12px 10px;font-size:13px;color:var(--text-faint)">No pages indexed in this space yet.</div>';
      return;
    }
    elNavTree.innerHTML = renderNavNodes(state.space.nav, state.space.key);
  }

  function renderArticle() {
    const sec = state.section;
    const sp = state.space;
    const page = sp && sp.pages ? sp.pages[state.pageSlug] : null;

    if (!sec || !sp || !page) {
      document.title = (DATA.siteTitle || "NightLib") + " Docs";
      elBreadcrumbs.innerHTML = sec ? '<span>' + escapeHtml(sec.title) + '</span>' + (sp ? '<span class="crumb-sep">/</span><span class="crumb-cur">' + escapeHtml(sp.title) + "</span>" : "") : "";
      elArticle.innerHTML =
        '<div class="empty-state">' +
          "<h2>" + escapeHtml(sp ? sp.title : "Documentation") + "</h2>" +
          "<p>" + (sp && sp.missing
            ? "This space directory (<code>" + escapeHtml(sp.directory || "") + "</code>) has not been populated yet. Run <code>python docs/build-viewer.py</code> again once its Markdown pages are written."
            : "No Markdown pages were found for this route.") + "</p>" +
        "</div>";
      elPager.innerHTML = "";
      elTocList.innerHTML = "";
      elTocCol.style.visibility = "hidden";
      elFooter.innerHTML = "<span>Built " + escapeHtml(DATA.builtAt) + "</span>";
      return;
    }

    document.title = page.title + " — " + DATA.siteTitle + " Docs";

    // Breadcrumbs
    const spHome = makeRoute(sec.path, sp.path, getDefaultPageSlug(sp));
    elBreadcrumbs.innerHTML =
      '<a href="' + escapeHtml(makeRoute(sec.path, getDefaultSpace(sec).path, getDefaultPageSlug(getDefaultSpace(sec)))) + '">' + escapeHtml(sec.title) + "</a>" +
      '<span class="crumb-sep">/</span>' +
      '<a href="' + escapeHtml(spHome) + '">' + escapeHtml(sp.title) + "</a>" +
      (page.slug ? '<span class="crumb-sep">/</span><span class="crumb-cur">' + escapeHtml(page.title) + "</span>" : "");

    const currentRoute = makeRoute(sec.path, sp.path, page.slug);
    const ctx = {
      currentRoute,
      repoPath: page.repoPath,
      description: page.description || "",
      leadInserted: false,
      seenSlugs: {},
      toc: []
    };

    let html = renderMarkdown(page.markdown || "", ctx);
    // Ensure page has an H1 and lead description even if markdown omitted H1
    if (!/<h1[\s>]/i.test(html)) {
      const lead = ctx.description ? '<p class="page-lead">' + renderInline(ctx.description, ctx) + "</p>" : "";
      html = "<h1>" + escapeHtml(page.title) + "</h1>" + lead + html;
    }
    elArticle.innerHTML = html;

    // Right TOC
    if (ctx.toc.length) {
      elTocCol.style.visibility = "visible";
      elTocList.innerHTML = ctx.toc.map(h =>
        '<li><a class="toc-link depth-' + h.level + '" href="' + escapeHtml(currentRoute + "#" + h.id) +
        '" data-toc-id="' + escapeHtml(h.id) + '">' + escapeHtml(h.text) + "</a></li>"
      ).join("");
    } else {
      elTocList.innerHTML = "";
      elTocCol.style.visibility = "hidden";
    }

    // Prev / Next Pagination in SUMMARY.md order
    const order = sp.order || [];
    const idx = order.indexOf(page.slug);
    const prevSlug = idx > 0 ? order[idx - 1] : null;
    const nextSlug = idx >= 0 && idx < order.length - 1 ? order[idx + 1] : null;
    let pagerHtml = "";
    if (prevSlug !== null && sp.pages[prevSlug]) {
      pagerHtml +=
        '<a class="pager-card prev" href="' + escapeHtml(makeRoute(sec.path, sp.path, prevSlug)) + '">' +
          '<span class="pager-dir">' + ICONS["arrow-left"] + " Previous</span>" +
          '<span class="pager-title">' + escapeHtml(sp.pages[prevSlug].title) + "</span>" +
        "</a>";
    }
    if (nextSlug !== null && sp.pages[nextSlug]) {
      pagerHtml +=
        '<a class="pager-card next" href="' + escapeHtml(makeRoute(sec.path, sp.path, nextSlug)) + '">' +
          '<span class="pager-dir">Next ' + ICONS["arrow-right"] + "</span>" +
          '<span class="pager-title">' + escapeHtml(sp.pages[nextSlug].title) + "</span>" +
        "</a>";
    }
    elPager.innerHTML = pagerHtml;
    elPager.style.display = pagerHtml ? "grid" : "none";

    const footerMeta = [DATA.siteTitle + " Docs"];
    if (DATA.version) footerMeta.push("v" + DATA.version);
    if (DATA.minecraftVersion) footerMeta.push("MC " + DATA.minecraftVersion);
    if (DATA.javaVersion) footerMeta.push("Java " + DATA.javaVersion);
    footerMeta.push("Built " + DATA.builtAt);
    elFooter.innerHTML =
      "<span>Source: <code>" + escapeHtml(page.repoPath) + "</code></span>" +
      "<span>" + escapeHtml(footerMeta.join(" · ")) + "</span>";
  }

  function scrollToAnchorOrTop(anchor) {
    if (anchor) {
      const target = document.getElementById(anchor);
      if (target) {
        target.scrollIntoView({ behavior: "smooth", block: "start" });
        return;
      }
    }
    window.scrollTo({ top: 0, behavior: "instant" });
  }

  function updateScrollSpy() {
    const links = Array.from(elTocList.querySelectorAll(".toc-link"));
    if (!links.length) return;
    const offset = 110;
    let activeId = links[0].dataset.tocId;
    for (const link of links) {
      const h = document.getElementById(link.dataset.tocId);
      if (h && h.getBoundingClientRect().top <= offset) {
        activeId = link.dataset.tocId;
      }
    }
    for (const link of links) {
      link.classList.toggle("active", link.dataset.tocId === activeId);
    }
  }

  let lastRouteKey = "";
  function renderRoute() {
    const parsed = parseHash();
    const routeKey = (parsed.sec ? parsed.sec.key : "") + "|" + (parsed.space ? parsed.space.key : "") + "|" + parsed.slug;
    state.section = parsed.sec;
    state.space = parsed.space;
    state.pageSlug = parsed.slug;
    state.anchor = parsed.anchor;

    if (routeKey !== lastRouteKey) {
      lastRouteKey = routeKey;
      renderTopHeader();
      renderSpaceSwitcher();
      renderSidebarNav();
      renderArticle();
      closeMobileDrawer();
    }
    scrollToAnchorOrTop(parsed.anchor);
    requestAnimationFrame(updateScrollSpy);
  }

  /* ========================================================================
     Global Fuzzy Search Engine (All Sections, Spaces, Headings, Body)
     ======================================================================== */
  const SEARCH_INDEX = [];
  for (const sec of DATA.sections) {
    for (const sp of sec.spaces) {
      for (const slug of Object.keys(sp.pages || {})) {
        const p = sp.pages[slug];
        SEARCH_INDEX.push({
          secKey: sec.key,
          secTitle: sec.title,
          spTitle: sp.title,
          title: p.title,
          titleLow: p.title.toLowerCase(),
          desc: p.description || "",
          descLow: (p.description || "").toLowerCase(),
          headings: (p.headings || []).map(h => ({ ...h, low: h.text.toLowerCase() })),
          body: p.searchText || "",
          bodyLow: (p.searchText || "").toLowerCase(),
          route: makeRoute(sec.path, sp.path, slug)
        });
      }
    }
  }

  function fuzzySubseqScore(query, target) {
    let qi = 0;
    let streak = 0;
    let score = 0;
    for (let ti = 0; ti < target.length && qi < query.length; ti++) {
      if (target[ti] === query[qi]) {
        qi++;
        streak++;
        score += 2 + streak;
      } else {
        streak = 0;
      }
    }
    return qi === query.length ? score : 0;
  }

  function highlightTerms(text, terms) {
    if (!terms.length) return escapeHtml(text);
    const escaped = terms.map(t => t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));
    const re = new RegExp("(" + escaped.join("|") + ")", "ig");
    return escapeHtml(text).replace(re, "<mark>$1</mark>");
  }

  function buildSnippet(body, queryLow, terms) {
    if (!body) return "";
    let pos = body.toLowerCase().indexOf(queryLow);
    if (pos < 0 && terms.length) {
      for (const t of terms) {
        pos = body.toLowerCase().indexOf(t);
        if (pos >= 0) break;
      }
    }
    if (pos < 0) return body.slice(0, 150) + (body.length > 150 ? "..." : "");
    const start = Math.max(0, pos - 55);
    const end = Math.min(body.length, pos + 135);
    return (start > 0 ? "..." : "") + body.slice(start, end).trim() + (end < body.length ? "..." : "");
  }

  function runSearch(rawQuery) {
    const q = rawQuery.trim().toLowerCase();
    const terms = q.split(/\s+/).filter(Boolean);
    const pool = state.searchFilter === "all"
      ? SEARCH_INDEX
      : SEARCH_INDEX.filter(d => d.secKey === state.searchFilter);

    if (!q) {
      return pool.slice(0, 12).map(d => ({
        doc: d,
        route: d.route,
        heading: null,
        snippet: d.desc || d.body.slice(0, 130),
        score: 1
      }));
    }

    const scored = [];
    for (const doc of pool) {
      let score = 0;
      let bestHeading = null;

      if (doc.titleLow === q) score += 260;
      else if (doc.titleLow.startsWith(q)) score += 170;
      else if (doc.titleLow.includes(q)) score += 120;

      if (doc.descLow.includes(q)) score += 55;

      for (const h of doc.headings) {
        if (h.low === q) { score += 140; bestHeading = h; break; }
        if (h.low.includes(q)) {
          score += 85;
          if (!bestHeading) bestHeading = h;
        }
      }

      if (doc.bodyLow.includes(q)) score += 45;

      if (terms.length > 1) {
        let allHit = true;
        for (const t of terms) {
          let hit = false;
          if (doc.titleLow.includes(t)) { score += 35; hit = true; }
          if (doc.descLow.includes(t)) { score += 18; hit = true; }
          if (doc.bodyLow.includes(t)) { score += 14; hit = true; }
          if (!hit) { allHit = false; break; }
        }
        if (allHit) score += 40;
      }

      if (score === 0 && q.length >= 3) {
        const fz = fuzzySubseqScore(q, doc.titleLow);
        if (fz > 0) score += Math.min(fz, 45);
      }

      if (score > 0) {
        scored.push({
          doc,
          route: bestHeading ? doc.route + "#" + bestHeading.id : doc.route,
          heading: bestHeading,
          snippet: buildSnippet(doc.body || doc.desc, q, terms),
          score
        });
      }
    }

    scored.sort((a, b) => b.score - a.score);
    return scored.slice(0, 24);
  }

  const elSearchBackdrop = document.getElementById("searchBackdrop");
  const elSearchInput = document.getElementById("searchInput");
  const elSearchFilters = document.getElementById("searchFilters");
  const elSearchResults = document.getElementById("searchResults");
  const elSearchCount = document.getElementById("searchCount");

  function renderSearchFilters() {
    const chips = [{ key: "all", title: "All Sections" }].concat(
      DATA.sections.map(s => ({ key: s.key, title: s.title }))
    );
    elSearchFilters.innerHTML = chips.map(c =>
      '<button type="button" class="search-chip' + (state.searchFilter === c.key ? " active" : "") +
      '" data-search-filter="' + escapeHtml(c.key) + '">' + escapeHtml(c.title) + "</button>"
    ).join("");
  }

  function renderSearchResults() {
    const q = elSearchInput.value;
    const terms = q.trim().toLowerCase().split(/\s+/).filter(Boolean);
    const matches = runSearch(q);
    state.searchMatches = matches;
    if (state.searchSelected >= matches.length) state.searchSelected = 0;

    elSearchCount.textContent = matches.length + (matches.length === 1 ? " result" : " results");

    if (!matches.length) {
      elSearchResults.innerHTML = '<div class="search-empty">No matches for <strong>' + escapeHtml(q) + "</strong>.</div>";
      return;
    }

    elSearchResults.innerHTML = matches.map((m, idx) => {
      const sel = idx === state.searchSelected ? " selected" : "";
      const crumb = m.doc.secTitle + " / " + m.doc.spTitle + (m.heading ? " / " + m.heading.text : "");
      return (
        '<a class="search-item' + sel + '" href="' + escapeHtml(m.route) + '" data-search-idx="' + idx + '">' +
          '<span class="search-item-crumb">' + escapeHtml(crumb) + "</span>" +
          '<span class="search-item-title">' + highlightTerms(m.doc.title, terms) + "</span>" +
          (m.snippet ? '<span class="search-item-snippet">' + highlightTerms(m.snippet, terms) + "</span>" : "") +
        "</a>"
      );
    }).join("");
  }

  function openSearch() {
    elSearchBackdrop.classList.add("open");
    renderSearchFilters();
    renderSearchResults();
    elSearchInput.focus();
    elSearchInput.select();
  }
  function closeSearch() {
    elSearchBackdrop.classList.remove("open");
  }

  /* ========================================================================
     Theme Toggle & Mobile Drawer
     ======================================================================== */
  const elThemeBtn = document.getElementById("themeToggle");
  function applyTheme(theme) {
    document.documentElement.setAttribute("data-theme", theme);
    elThemeBtn.innerHTML = theme === "dark" ? ICONS.sun : ICONS.moon;
    elThemeBtn.title = theme === "dark" ? "Switch to light mode" : "Switch to dark mode";
    try { localStorage.setItem("nightlib-docs-theme", theme); } catch (_) {}
  }

  function initTheme() {
    let saved = null;
    try { saved = localStorage.getItem("nightlib-docs-theme"); } catch (_) {}
    if (saved === "light" || saved === "dark") { applyTheme(saved); return; }
    applyTheme("dark");
  }

  function openMobileDrawer() {
    elSidebar.classList.add("open");
    elDrawerBackdrop.classList.add("open");
  }
  function closeMobileDrawer() {
    elSidebar.classList.remove("open");
    elDrawerBackdrop.classList.remove("open");
  }

  /* ========================================================================
     Event Wiring
     ======================================================================== */
  elThemeBtn.addEventListener("click", () => {
    const cur = document.documentElement.getAttribute("data-theme") || "dark";
    applyTheme(cur === "dark" ? "light" : "dark");
  });

  document.getElementById("menuBtn").addEventListener("click", () => {
    if (elSidebar.classList.contains("open")) closeMobileDrawer();
    else openMobileDrawer();
  });
  elDrawerBackdrop.addEventListener("click", closeMobileDrawer);

  document.getElementById("searchTrigger").addEventListener("click", openSearch);
  elSearchBackdrop.addEventListener("click", (e) => { if (e.target === elSearchBackdrop) closeSearch(); });
  elSearchInput.addEventListener("input", () => { state.searchSelected = 0; renderSearchResults(); });

  elSearchFilters.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-search-filter]");
    if (!btn) return;
    state.searchFilter = btn.dataset.searchFilter;
    state.searchSelected = 0;
    renderSearchFilters();
    renderSearchResults();
    elSearchInput.focus();
  });

  elSearchResults.addEventListener("click", (e) => {
    const item = e.target.closest(".search-item");
    if (item) closeSearch();
  });

  // Keyboard shortcuts: Ctrl+K / Cmd+K / '/' to search, arrows/Enter/Esc in modal
  document.addEventListener("keydown", (e) => {
    const searchOpen = elSearchBackdrop.classList.contains("open");
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
      e.preventDefault();
      if (searchOpen) closeSearch(); else openSearch();
      return;
    }
    if (!searchOpen && e.key === "/" && !/INPUT|TEXTAREA|SELECT/.test((document.activeElement || {}).tagName || "")) {
      e.preventDefault();
      openSearch();
      return;
    }
    if (!searchOpen) return;
    if (e.key === "Escape") { e.preventDefault(); closeSearch(); return; }
    if (e.key === "ArrowDown") {
      e.preventDefault();
      if (state.searchMatches.length) {
        state.searchSelected = (state.searchSelected + 1) % state.searchMatches.length;
        renderSearchResults();
        const sel = elSearchResults.querySelector(".search-item.selected");
        if (sel) sel.scrollIntoView({ block: "nearest" });
      }
    } else if (e.key === "ArrowUp") {
      e.preventDefault();
      if (state.searchMatches.length) {
        state.searchSelected = (state.searchSelected - 1 + state.searchMatches.length) % state.searchMatches.length;
        renderSearchResults();
        const sel = elSearchResults.querySelector(".search-item.selected");
        if (sel) sel.scrollIntoView({ block: "nearest" });
      }
    } else if (e.key === "Enter") {
      const m = state.searchMatches[state.searchSelected];
      if (m) {
        e.preventDefault();
        closeSearch();
        window.location.hash = m.route;
      }
    }
  });

  // Sidebar collapsible groups
  elNavTree.addEventListener("click", (e) => {
    const toggle = e.target.closest("[data-nav-toggle]");
    if (!toggle) return;
    e.preventDefault();
    const id = toggle.dataset.navToggle;
    if (state.collapsedKeys.has(id)) state.collapsedKeys.delete(id);
    else state.collapsedKeys.add(id);
    renderSidebarNav();
  });

  // Delegated interactions inside rendered article (Copy Code + GitBook Tabs)
  elArticle.addEventListener("click", (e) => {
    const copyBtn = e.target.closest("[data-copy-code]");
    if (copyBtn) {
      const block = copyBtn.closest(".code-block");
      const codeEl = block && block.querySelector("pre code");
      if (!codeEl) return;
      const text = codeEl.textContent || "";
      const done = () => {
        copyBtn.classList.add("copied");
        copyBtn.innerHTML = ICONS.check + "<span>Copied</span>";
        setTimeout(() => {
          copyBtn.classList.remove("copied");
          copyBtn.innerHTML = ICONS.copy + "<span>Copy</span>";
        }, 1600);
      };
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done).catch(() => fallbackCopy(text, done));
      } else {
        fallbackCopy(text, done);
      }
      return;
    }

    const tabBtn = e.target.closest(".gb-tab-btn");
    if (tabBtn) {
      const group = tabBtn.dataset.tabGroup;
      const idx = tabBtn.dataset.tabIdx;
      const container = tabBtn.closest(".gb-tabs");
      if (!container) return;
      container.querySelectorAll('.gb-tab-btn[data-tab-group="' + group + '"]').forEach(b => {
        b.classList.toggle("active", b.dataset.tabIdx === idx);
      });
      container.querySelectorAll('.gb-tab-panel[data-tab-panel="' + group + '"]').forEach(p => {
        p.classList.toggle("active", p.dataset.tabIdx === idx);
      });
    }
  });

  function fallbackCopy(text, cb) {
    const ta = document.createElement("textarea");
    ta.value = text;
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand("copy"); } catch (_) {}
    document.body.removeChild(ta);
    cb();
  }

  let scrollTick = false;
  window.addEventListener("scroll", () => {
    if (!scrollTick) {
      scrollTick = true;
      requestAnimationFrame(() => { scrollTick = false; updateScrollSpy(); });
    }
  }, { passive: true });

  window.addEventListener("hashchange", renderRoute);

  initTheme();
  renderRoute();
})();
</script>
</body>
</html>
"""


def render_html(payload: Dict[str, Any]) -> str:
    site_title = payload.get("siteTitle", "NightLib")
    safe_title = (
        site_title.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace('"', "&quot;")
    )
    embedded_json = safe_json_for_script(payload)
    return (
        HTML_TEMPLATE.replace("__SITE_TITLE__", safe_title).replace(
            "__DOCS_JSON__", embedded_json
        )
    )


def main(argv: Optional[List[str]] = None) -> int:
    default_root = Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(
        description="Build self-contained NightLib GitBook HTML viewer (docs/index.html)."
    )
    parser.add_argument(
        "--config",
        type=Path,
        default=default_root / "gitbook-docs.yaml",
        help="Path to gitbook-docs.yaml (default: <repo>/gitbook-docs.yaml)",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=default_root / "docs" / "index.html",
        help="Path to generated viewer HTML (default: <repo>/docs/index.html)",
    )
    parser.add_argument(
        "--strict",
        action="store_true",
        help="Exit non-zero if any space directory, SUMMARY entry, or relative link has warnings.",
    )
    args = parser.parse_args(argv)

    config_path = args.config.resolve()
    if not config_path.is_file():
        print(f"ERROR: Config file not found: {config_path}", file=sys.stderr)
        return 1

    repo_root = config_path.parent
    payload, warnings, errors = build_site_payload(repo_root, config_path)

    if errors:
        print("SCHEMA / CONFIG ERRORS:", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        return 1

    html = render_html(payload)
    output_path = args.output.resolve()
    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_text(html, encoding="utf-8")

    # Summary report
    total_spaces = 0
    total_pages = 0
    print(f"Built {output_path} ({len(html.encode('utf-8')):,} bytes)")
    for sec in payload["sections"]:
        print(f"  Section [{sec['key']}] {sec['title']} (/{sec['path']})")
        for sp in sec["spaces"]:
            total_spaces += 1
            count = len(sp["pages"])
            total_pages += count
            status = "MISSING DIR" if sp["missing"] else f"{count} pages"
            print(f"    - Space [{sp['key']}] {sp['title']} ({sp['directory']}) -> {status}")

    print(f"Total: {len(payload['sections'])} sections, {total_spaces} spaces, {total_pages} pages")
    if warnings:
        print(f"Warnings ({len(warnings)}):")
        for w in warnings:
            print(f"  ! {w}")
        if args.strict:
            print("FAILED (--strict mode treats warnings as errors).", file=sys.stderr)
            return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
