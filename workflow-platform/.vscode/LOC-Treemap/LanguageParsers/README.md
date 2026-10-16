# Custom Language Parsers

Place your custom language parser files here (*.ps1).

## How to Create a Parser

1. Copy TEMPLATE.ps1 as a starting point
2. Rename it to YourLanguage.ps1 (e.g., Python.ps1)
3. Add .EXTENSIONS metadata (e.g., .py)
4. Implement Get-YourLanguageBlocks function
5. Implement Get-YourLanguageCommentPatterns function
6. Reload VS Code and run the treemap command

## Requirements

- Use the shared helper: New-CodeBlock for consistent structure
- Each code block must have: Type, Name, LOC, Line (starting line number)
- Comment patterns are used to filter out comment lines when counting LOC

## Example

See TEMPLATE.ps1 for a complete example with documentation.

Bundled parsers (PowerShell, C#, AutoHotkey) are available for reference in the extension installation directory.
