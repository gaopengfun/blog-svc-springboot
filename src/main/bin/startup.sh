#!/bin/sh

export JAVA_HOME=$JAVA_HOME8
export PATH=$JAVA_HOME/bin:$PATH

if [ -z "$1" ]; then
	echo "请在参数中指定进程id文件的名称！"
	exit 1
fi

CURRENT_DIR=$(pwd)
PROJECT_DIR=$CURRENT_DIR"/.."

CLASSPATH=
CLASSPATH=$CLASSPATH:$PROJECT_DIR

CLASSPATH=$CLASSPATH:$CURRENT_DIR"/../lib/*"

# echo $CLASSPATH

APPNAME=com.genesis.blog.webapp.RunApplication

java -Xms${app.mem} -Xmx${app.mem} -classpath "$CLASSPATH" $APPNAME start >/dev/null 2>&1 &

echo $! > "./${project.artifactId}-$1.pid"

echo "started successfully >>>>>>>>>>"

