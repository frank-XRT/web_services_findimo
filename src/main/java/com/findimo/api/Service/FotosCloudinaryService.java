package com.findimo.api.Service;

public interface FotosCloudinaryService {

    boolean configurado();

    String guardar(String id, String formato, byte[] foto);

    void quitar(String id);
}
