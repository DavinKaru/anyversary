#!/bin/sh
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at https://mozilla.org/MPL/2.0/.

# Fails if a source file lacks the MPL-2.0 notice (Exhibit A) near its top.
# Checks every Kotlin, Gradle script, Swift and shell file in the repository (tracked or new, not ignored); the Gradle wrapper scripts
# are Gradle's own (Apache-2.0) and are skipped. Run from anywhere in the repository.
set -eu
cd "$(git rev-parse --show-toplevel)"

missing=$(git ls-files --cached --others --exclude-standard '*.kt' '*.kts' '*.swift' '*.sh' | grep -v -e '^gradlew' | while IFS= read -r file; do
    head -n 6 "$file" | grep -q 'This Source Code Form is subject to the terms of the Mozilla Public' || echo "$file"
done)

if [ -n "$missing" ]; then
    echo "These source files need the MPL-2.0 header at the top:"
    echo "$missing" | sed 's/^/  /'
    echo
    echo "Add this to the top of each file (as # comments in shell scripts):"
    echo "/*"
    echo " * This Source Code Form is subject to the terms of the Mozilla Public"
    echo " * License, v. 2.0. If a copy of the MPL was not distributed with this"
    echo " * file, You can obtain one at https://mozilla.org/MPL/2.0/."
    echo " */"
    exit 1
fi
echo "All source files carry the MPL-2.0 header."
