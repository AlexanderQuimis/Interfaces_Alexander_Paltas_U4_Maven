package modelo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class JsonDAO {

    private final Gson gson;

    public JsonDAO() {

        gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
    }

    // Exportar lista a JSON
    public void exportarJSON(List<persona> contactos)
            throws IOException {

        FileWriter writer =
                new FileWriter("contactos.json");

        gson.toJson(contactos, writer);

        writer.close();
    }

    // Importar lista desde JSON
    public List<persona> importarJSON(File archivo)
        throws IOException {

        FileReader reader =
                new FileReader(archivo);

        Type tipoLista =
                new TypeToken<List<persona>>(){}.getType();

        List<persona> contactos =
                gson.fromJson(reader, tipoLista);

        reader.close();

        return contactos != null
                ? contactos
                : new ArrayList<>();
    }

}