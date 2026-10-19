package ec.com.prograwebs.facturacion;

import java.sql.DriverManager;
import java.util.Base64;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import ec.com.prograwebs.facturacion.sri.infrastructure.SecretCipher;
import static org.junit.jupiter.api.Assertions.*;

class BackupRestoreIntegrationTest extends PostgresTestSupport {
    @Test void customDumpRestoresSchemaCompanyAndEncryptedCertificate() throws Exception {
        String suffix=UUID.randomUUID().toString().replace("-","");
        String source="backup_"+suffix,target="restore_"+suffix,dump="/tmp/"+suffix+".dump";
        command("createdb","-U",POSTGRES.getUsername(),source);
        String sourceUrl=url(source),targetUrl=url(target);
        Flyway.configure().dataSource(sourceUrl,POSTGRES.getUsername(),POSTGRES.getPassword()).load().migrate();
        UUID company=UUID.randomUUID();
        var cipher=new SecretCipher(Base64.getEncoder().encodeToString(new byte[32]));
        byte[] clear="SYNTHETIC-BACKUP-NOT-A-CERTIFICATE".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try(var connection=DriverManager.getConnection(sourceUrl,POSTGRES.getUsername(),POSTGRES.getPassword())) {
            try(var stmt=connection.prepareStatement("INSERT INTO app.companies(id,ruc,legal_name,status,created_at,updated_at) VALUES(?,'1799999999001','Backup fixture','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")) { stmt.setObject(1,company);stmt.executeUpdate(); }
            try(var stmt=connection.prepareStatement("INSERT INTO app.sri_certificates(company_id,encrypted_bundle) VALUES(?,?)")) { stmt.setObject(1,company);stmt.setBytes(2,cipher.encrypt(company,clear));stmt.executeUpdate(); }
        }
        command("pg_dump","-U",POSTGRES.getUsername(),"-d",source,"-Fc","-f",dump);
        command("createdb","-U",POSTGRES.getUsername(),target);
        command("pg_restore","-U",POSTGRES.getUsername(),"-d",target,"--exit-on-error",dump);
        Flyway.configure().dataSource(targetUrl,POSTGRES.getUsername(),POSTGRES.getPassword()).load().validate();
        try(var connection=DriverManager.getConnection(targetUrl,POSTGRES.getUsername(),POSTGRES.getPassword());
            var stmt=connection.prepareStatement("SELECT c.legal_name,s.encrypted_bundle FROM app.companies c JOIN app.sri_certificates s ON s.company_id=c.id WHERE c.id=?")) {
            stmt.setObject(1,company);
            try(var result=stmt.executeQuery()) { assertTrue(result.next());assertEquals("Backup fixture",result.getString(1));assertArrayEquals(clear,cipher.decrypt(company,result.getBytes(2))); }
        }
        // Both databases and the dump exist only inside the disposable Testcontainer.
    }
    private String url(String database) { return "jdbc:postgresql://"+POSTGRES.getHost()+":"+POSTGRES.getMappedPort(5432)+"/"+database; }
    private void command(String... args) throws Exception { var result=POSTGRES.execInContainer(args);assertEquals(0,result.getExitCode(),result.getStderr()); }
}
