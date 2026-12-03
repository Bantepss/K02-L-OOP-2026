package nangorblast.map;

import nangorblast.common.Position;

public class Gate {
    private final Position position;
    private GateState state;
    private boolean pendingClose;

    public Gate(Position position) {
        this.position = position;
        this.state = GateState.CLOSED;
        this.pendingClose = false;
    }

    // Membuka Gate dan membatalkan penundaan tutup bila Switch diinjak ulang
    public void open() {
        this.state = GateState.OPEN;
        this.pendingClose = false;
    }

    // Meminta Gate menutup, akan menutup jika tile kosong.
    public void requestClose(boolean isTileOccupied) {
        if (state == GateState.CLOSED) {
            pendingClose = false;
            return;
        }
        if (isTileOccupied) {
            pendingClose = true;
        } else {
            state = GateState.CLOSED;
            pendingClose = false;
        }
    }

    // Dipanggil setiap tick untuk menyelesaikan penutupan yang tertunda saat tile sudah kosong.
    public void tryClose(boolean isTileOccupied) {
        if (pendingClose && !isTileOccupied) {
            state = GateState.CLOSED;
            pendingClose = false;
        }
    }

    public Position getPosition() {
        return position;
    }

    public GateState getState() {
        return state;
    }

    public boolean isClosed() {
        return state == GateState.CLOSED;
    }

    public boolean isPendingClose() {
        return pendingClose;
    }
}