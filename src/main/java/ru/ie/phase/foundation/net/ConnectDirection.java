package ru.ie.phase.foundation.net;

public enum ConnectDirection {
    NORTH {
        @Override
        public ConnectDirection invert() {
            return SOUTH;
        }
    },
    SOUTH {
        @Override
        public ConnectDirection invert() {
            return NORTH;
        }
    },
    WEST {
        @Override
        public ConnectDirection invert() {
            return EAST;
        }
    },
    EAST {
        @Override
        public ConnectDirection invert() {
            return WEST;
        }
    },
    UP {
        @Override
        public ConnectDirection invert() {
            return DOWN;
        }
    },
    DOWN {
        @Override
        public ConnectDirection invert() {
            return UP;
        }
    };

    public abstract ConnectDirection invert();

}
