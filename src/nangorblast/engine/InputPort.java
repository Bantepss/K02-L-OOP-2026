package nangorblast.engine;

import nangorblast.input.InputAction;

/** Sumber input keyboard real-time. Dipenuhi oleh InputHandler milik Defina. */
public interface InputPort {

    /** Mengambil satu perintah tanpa menunggu; null bila tidak ada. */
    InputAction pollAction();
}
