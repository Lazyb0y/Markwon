# Security policy

## Supported versions

Security fixes go into `main` and the next release. Older releases aren't updated.

## Reporting a vulnerability

Don't report security vulnerabilities in issues or pull requests. Report them privately instead: open the repository's **Security** tab and choose **Report a vulnerability**. Only the maintainers can see the report.

Markwon renders text that apps often get from other people, so these count as vulnerabilities, for example:

- Markdown or HTML input that crashes the app, makes it hang, or uses excessive memory
- Links or images that get past a link resolver, image handler or scheme check the app configured
- Anything that runs code or reads data the app didn't intend

Include as much as you can:

- What the problem is and its possible impact
- The input that triggers it, or a proof of concept
- The affected Markwon version or commit, and the modules involved
- The Android version and device or emulator

If the problem is in a library Markwon uses, such as the commonmark-java parser, report it to that project as well.

## What happens next

- You'll get a reply in the report, where the fix is discussed and coordinated.
- Once a fixed release is out, the advisory and its release notes credit you if you want.
- Keep the details private until the fixed release is out.
