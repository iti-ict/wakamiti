#!/bin/bash

#
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at https://mozilla.org/MPL/2.0/.
#

# collect arguments
args=()
for i in "$@"; do
	if [[ "$i" =~ \ |\' ]]  #if contains spaces
	then
		args+=("\"$i\"")
	else
		args+=("$i")
	fi
done

echo Executing at $(date): wakamiti ${args[@]}

# The container starts as root only to adapt the 'wakamiti' user to the owner of the mounted working directory,
# so the generated files belong to the host user. Wakamiti itself never runs as root.
if [ "$(id -u)" = "0" ]; then
	uid=$(stat -c %u /wakamiti 2>/dev/null)
	gid=$(stat -c %g /wakamiti 2>/dev/null)
	if [[ "$uid" =~ ^[0-9]+$ && "$gid" =~ ^[0-9]+$ && "$uid" != "0" && "$gid" != "0" \
			&& ( "$uid" != "$(id -u wakamiti)" || "$gid" != "$(id -g wakamiti)" ) ]]; then
		sed -i "s/^wakamiti:\([^:]*\):[0-9]*:[0-9]*:/wakamiti:\1:$uid:$gid:/" /etc/passwd
		sed -i "s/^wakamitigroup:\([^:]*\):[0-9]*:/wakamitigroup:\1:$gid:/" /etc/group
		# do not cross into mounted volumes (e.g. the module repository)
		find /home/wakamiti -xdev ! -user "$uid" -exec chown "$uid:$gid" {} +
	fi
	# the module repository is usually a mounted volume (skipped by the -xdev above), and it may have been created by a
	# previous image version or with another owner, so make sure Wakamiti can write to it
	repository_uid=$(id -u wakamiti)
	repository_gid=$(id -g wakamiti)
	if [ -d "$WAKAMITI_REPOSITORY" ]; then
		find "$WAKAMITI_REPOSITORY/" \( ! -user "$repository_uid" -o ! -group "$repository_gid" \) \
			-exec chown "$repository_uid:$repository_gid" {} +
	fi
	export HOME=/home/wakamiti
	exec su-exec wakamiti:wakamitigroup wakamiti "$@"
fi

exec wakamiti "$@"