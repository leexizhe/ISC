package sg.isc.registration.testutil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/** Runs requests on real threads released together by a start gate, to provoke races. */
public final class Concurrently {

    private Concurrently() {}

    public static <T> List<T> run(int threads, IntFunction<T> task) throws Exception {
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<T>> futures = IntStream.range(0, threads)
                    .mapToObj(index -> executor.submit(() -> {
                        startGate.await();
                        return task.apply(index);
                    }))
                    .toList();
            startGate.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
