package nangorblast.input;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import nangorblast.engine.InputPort;

public class InputHandler implements InputPort {

    private static final int QUEUE_CAPACITY = 32;

    private final BlockingQueue<InputAction> queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);

    public boolean submitKey(char key) {
        try {
            return queue.offer(InputValidator.validate(key));
        } catch (InvalidInputException e) {
            queue.offer(InputAction.INVALID);
            return false;
        }
    }

    @Override
    public InputAction pollAction() {
        return queue.poll();
    }

    public InputAction waitAction() throws InterruptedException {
        return queue.take();
    }

    public void clear() {
        queue.clear();
    }
}