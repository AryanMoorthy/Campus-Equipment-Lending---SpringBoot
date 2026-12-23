package edu.sst.campusequipmentlending.exception;

public class EquipmentItemNotFoundException extends RuntimeException {
    public EquipmentItemNotFoundException(String message) {
        super(message);
    }
}
