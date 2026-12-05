package io.github.duartqx.ddql;

import java.util.function.Consumer;

public sealed interface OnConflict permits OnConflictImpl {

  OnConflict onConstraint(Object name);

  OnConflict where(Object expression);

  void doNothing();

  void doUpdate(Consumer<Update> block);

  void doSelect(Consumer<Select> block);

  interface Update {

    Update set(Object column, Object value);

    String excluded(Object column);

    Update where(Object expression);
  }

  interface Select {

    Select forUpdate();

    Select forNoKeyUpdate();

    Select forShare();

    Select forKeyShare();

    Select where(Object expression);
  }
}
