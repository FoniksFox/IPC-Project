package javafxmlapplication.data;

import java.io.IOException;
import java.util.List;

/**
 * Contract for loading and saving one kind of application data.
 *
 * @param <T> type of record stored by this repository
 */
public interface DataRepository<T> {

    List<T> loadAll() throws IOException;

    void saveAll(List<T> records) throws IOException;
}
