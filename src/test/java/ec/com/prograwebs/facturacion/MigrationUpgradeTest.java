package ec.com.prograwebs.facturacion;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class MigrationUpgradeTest extends PostgresTestSupport {
 @Test void upgradingVersionSevenPreservesExistingCompany()throws Exception{
  String name="upgrade_"+UUID.randomUUID().toString().replace("-","");
  try(var connection=DriverManager.getConnection(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword());var statement=connection.createStatement()){statement.execute("CREATE DATABASE "+name);}
  String url="jdbc:postgresql://"+POSTGRES.getHost()+":"+POSTGRES.getMappedPort(5432)+"/"+name;
  Flyway.configure().dataSource(url,POSTGRES.getUsername(),POSTGRES.getPassword()).target("7").load().migrate();
  UUID company=UUID.randomUUID();
  try(var connection=DriverManager.getConnection(url,POSTGRES.getUsername(),POSTGRES.getPassword());var statement=connection.prepareStatement("INSERT INTO app.companies(id,ruc,legal_name,status,created_at,updated_at) VALUES(?,'1799999999001','Preserved','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")){statement.setObject(1,company);statement.executeUpdate();}
  var flyway=Flyway.configure().dataSource(url,POSTGRES.getUsername(),POSTGRES.getPassword()).load();assertEquals(10,flyway.migrate().migrationsExecuted);flyway.validate();
  try(var connection=DriverManager.getConnection(url,POSTGRES.getUsername(),POSTGRES.getPassword());var statement=connection.prepareStatement("SELECT legal_name,version FROM app.companies WHERE id=?")){statement.setObject(1,company);try(var rows=statement.executeQuery()){assertTrue(rows.next());assertEquals("Preserved",rows.getString(1));assertEquals(0,rows.getLong(2));}}
 }
}
