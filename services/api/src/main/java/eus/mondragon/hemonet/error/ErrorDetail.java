package eus.mondragon.hemonet.error;

/** One validation problem: the offending field and what is wrong with it. */
public record ErrorDetail(String field, String message) { }
