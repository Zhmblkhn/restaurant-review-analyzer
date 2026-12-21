package kz.reviewlens.importer;

import java.util.List;

public class InvalidRowException extends Exception {

    public InvalidRowException(List<String> reasons) {
        super(String.join("; ", reasons));
    }
}
