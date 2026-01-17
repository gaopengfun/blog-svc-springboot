#!/bin/sh

if [ -z "$1" ]; then
        echo "请在参数中指定进程id文件的名称！"
        exit 1
fi

kill -9 `cat "./${project.artifactId}-$1.pid"`

rm -f "./${project.artifactId}-$1.pid" >/dev/null 2>&1

echo "stopped successfully"
