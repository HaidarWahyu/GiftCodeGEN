public class SaldoVoucher extends Hadiah {
    private final int nominal;

    public SaldoVoucher(int nominal) {
        super("Voucher Saldo Rp" + nominal, nominal);
        this.nominal = nominal;
    }

    public int getNominal() {
        return nominal;
    }

    @Override
    public String keTeks() {
        return "SALDO|" + nominal;
    }

    @Override
    public String pesanHadiah() {
        return "Saldo bertambah Rp" + nominal;
    }
}
