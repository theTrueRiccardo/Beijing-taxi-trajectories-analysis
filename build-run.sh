if [ -z "$1" ]; then
    echo "Error: you must pass as argument the path of the data directory in which taxi files are stored" >&2
    exit 1
fi

set -e

SRC_DATASET_DIR=$1
npm --prefix ./frontend/my-app install
npm --prefix ./frontend/my-app run build

rm -rf ./backend/public
mkdir ./backend/public
cp -r ./frontend/my-app/dist/my-app/* ./backend/public
cp -r ./resources ./backend/public

echo "Frontend is built and put inside the server directory"

(cd ./backend && sbt dist)

echo "Backend is built"

docker build -t taxi-trajectories .

docker run \
  --detach \
  --name taxi-trajectories \
  --publish 9000:9000 \
  --mount "type=bind,source=${SRC_DATASET_DIR},target=/taxi-app/data"  \
  taxi-trajectories:latest