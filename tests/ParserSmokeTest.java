import br.com.torqueevolution.obd.ObdResponseParser;
import br.com.torqueevolution.obd.AdapterInfo;
import br.com.torqueevolution.obd.DtcCatalog;
import br.com.torqueevolution.data.J1939FrameParser;
public class ParserSmokeTest {
  public static void main(String[] args) {
    if (!AdapterInfo.protocolName("A6").contains("11 bits / 500")) throw new AssertionError("ATDPN protocol 6 mapping failed");
    if (!AdapterInfo.protocolName("A9").contains("29 bits / 250")) throw new AssertionError("ATDPN protocol 9 mapping failed");
    if (!AdapterInfo.protocolName("A?").contains("Desconhecido")) throw new AssertionError("Unknown ATDPN must remain unknown");
    if (!AdapterInfo.format("ELM327 v1.5", "OBDII to RS232 Interpreter", "A6").contains("11 bits / 500")) throw new AssertionError("Adapter info formatting failed");
    var readings = ObdResponseParser.parsePidResponse("7E8 04 41 0C 1A F8");
    if (readings.size()!=1 || !"1726".equals(readings.get(0).value)) throw new AssertionError("RPM parse failed: "+readings.size());
    var speed = ObdResponseParser.parsePidResponse("7E8 03 41 0D 64");
    if (speed.size()!=1 || !"100".equals(speed.get(0).value)) throw new AssertionError("Speed parse failed");
    var dtcs = ObdResponseParser.parseDtcs("43 01 33 00 00");
    if (dtcs.size()!=1 || !"P0133".equals(dtcs.get(0))) throw new AssertionError("DTC parse failed: "+dtcs);
    var frame = J1939FrameParser.parseElmLine("18F00400 8 FF FF FF 68 13 FF FF FF");
    if (frame==null || frame.pgn!=61444 || frame.sourceAddress!=0 || !"FFFFFF6813FFFFFF".equals(frame.payload)) throw new AssertionError("J1939 frame parse failed: "+(frame==null?"null":frame.pgn+" "+frame.payload));
    var supported = ObdResponseParser.parseSupportedPids("7E8 06 41 00 BE 1F A8 13");
    if (supported.isEmpty() || !supported.contains(0x0C)) throw new AssertionError("Supported PID bitmap parse failed: "+supported);
    if (!ObdResponseParser.parseSupportedPids("7E8 03 41 00 BE 1F\n7E9 03 A8 13").isEmpty())
      throw new AssertionError("Supported PID bitmap must not be assembled across ECU lines");
    if (!ObdResponseParser.parseSupportedPids("7E8 03 41 21 BE 1F A8 13").isEmpty())
      throw new AssertionError("Unsupported bitmap base must be rejected");
    String readiness = ObdResponseParser.parseReadiness("7E8 06 41 01 81 07 65 00");
    if (!readiness.contains("MIL: ACESO") || !readiness.contains("DTC armazenados: 1") || !readiness.contains("\nMotor:")) throw new AssertionError("Readiness parse/line-break failed: "+readiness);
    var multi = ObdResponseParser.parsePidResponse("7E8 04 41 0C 1A F8\n7E9 03 41 0D 32");
    var sameLineMulti = ObdResponseParser.parsePidResponse("410C1AF8410D32");
    if (sameLineMulti.size()!=2 || !"1726".equals(sameLineMulti.get(0).value) || !"50".equals(sameLineMulti.get(1).value))
      throw new AssertionError("Consecutive PID records in one ELM line failed: "+sameLineMulti.size());
    if (multi.size()!=2 || !"1726".equals(multi.get(0).value) || !"50".equals(multi.get(1).value))
      throw new AssertionError("Multi ECU/multi PID response failed: "+multi.size());
    var coolant = ObdResponseParser.parsePidResponse("7E8 03 41 05 7B");
    if (coolant.size()!=1 || !"83".equals(coolant.get(0).value)) throw new AssertionError("Coolant PID failed");
    var maf = ObdResponseParser.parsePidResponse("7E8 04 41 10 13 88");
    if (maf.size()!=1 || !"50".equals(maf.get(0).value)) throw new AssertionError("MAF PID failed");
    var mafBoth = ObdResponseParser.parsePidResponse("7E8 06 41 66 00 20 00 40");
    if (mafBoth.size()!=1 || !"1".equals(mafBoth.get(0).value) || !mafBoth.get(0).unit.contains("Sensor B: 2.00")) throw new AssertionError("MAF PID 66 four-byte parse failed: "+mafBoth);
    var oxygen = ObdResponseParser.parsePidResponse("7E8 04 41 14 64 80");
    if (oxygen.size()!=1 || !"0.50".equals(oxygen.get(0).value) || !oxygen.get(0).unit.contains("Correção curta: 0.00%")) throw new AssertionError("Oxygen sensor PID parse failed: "+oxygen);
    if (!ObdResponseParser.parsePidResponse("7E8 03 41 12 01").isEmpty()) throw new AssertionError("Bitfield PID 12 must not be exposed as a scalar reading");
    if (!ObdResponseParser.parsePidResponse("7E8 03 41 13 FF").isEmpty()) throw new AssertionError("Bitfield PID 13 must not be exposed as a scalar reading");
    if (!ObdResponseParser.parsePidResponse("7E8 03 41 1D FF").isEmpty()) throw new AssertionError("Bitfield PID 1D must not be exposed as a scalar reading");
    if (!ObdResponseParser.parsePidResponse("7E8 03 41 67 50").isEmpty() || !ObdResponseParser.parsePidResponse("7E8 03 41 68 50").isEmpty()) throw new AssertionError("Multi-sensor PIDs 67/68 must not be parsed as single-byte scalar readings");
    var fuel = ObdResponseParser.parsePidResponse("7E8 03 41 2F 80");
    if (fuel.size()!=1 || !"50.20".equals(fuel.get(0).value)) throw new AssertionError("Fuel level PID failed");
    var multiEcuDtcs = ObdResponseParser.parseDtcs("7E8 06 43 01 33 00 00\\n7E9 06 43 01 01 00 00");
    if (multiEcuDtcs.size()!=2 || !multiEcuDtcs.contains("P0133") || !multiEcuDtcs.contains("P0101")) throw new AssertionError("Multi-ECU DTC parsing failed: "+multiEcuDtcs);
    var pending = ObdResponseParser.parseDtcs("47 01 01 00 00");
    if (pending.size()!=1 || !"P0101".equals(pending.get(0))) throw new AssertionError("Pending DTC parse failed: "+pending);
    if (!ObdResponseParser.parsePidResponse("NO DATA").isEmpty()) throw new AssertionError("Invalid response must not create readings");
    String vin = ObdResponseParser.parseVin("7E8 10 14 49 02 01 31 48 47 43 4D 38 32 36 33 33 41 30 30 34 33 35 32 00");
    if (!"1HGCM82633A004352".equals(vin)) throw new AssertionError("VIN parse failed: " + vin);
    if (!readiness.contains("Catalisador: concluído") || !readiness.contains("Aquecedor do sensor de oxigênio: concluído"))
      throw new AssertionError("Spark readiness C/D bit mapping failed: " + readiness);
    String dieselReadiness = ObdResponseParser.parseReadiness("7E8 06 41 01 00 0F E9 08");
    if (!dieselReadiness.contains("diesel") || !dieselReadiness.contains("Pressão de sobrealimentação: INCOMPLETO")
        || !dieselReadiness.contains("Filtro de partículas: concluído"))
      throw new AssertionError("Diesel readiness mapping failed: " + dieselReadiness);
    if (!"P0133".equals(ObdResponseParser.parseFreezeFrameDtc("7E8 04 42 02 01 33"))) throw new AssertionError("Freeze-frame DTC parse failed");
    if (!DtcCatalog.describe("P0420").contains("catalisador")) throw new AssertionError("DTC description missing");
    if (!DtcCatalog.describe("U0100").contains("Comunicação")) throw new AssertionError("Generic DTC fallback missing");
    System.out.println("OK: OBD RPM, speed, coolant, MAF, fuel, stored/pending DTC, supported PIDs, readiness, multi-ECU and J1939 frame parsers");
  }
}
