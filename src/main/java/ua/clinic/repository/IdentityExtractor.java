package ua.clinic.repository;

@FunctionalInterface
public interface IdentityExtractor<T> {

    String identityOf(T item);
}