public class ProductRepository extends BaseRepository<Product> {

    public ProductRepository() {
        super("products.csv");
    }


    protected String entityToLine(Product product) {
        return product.getId() + "," +
               product.getTitle() + "," +
               product.getDescription() + "," +
               product.getPrice();
    }


    protected Product lineToEntity(String line) {
        String[] parts = line.split(",");
        if (parts.length < 4) return null;

        return new Product(
                   Long.parseLong(parts[0]),
                   parts[1],
                   parts[2],
                   Long.parseLong(parts[3])
               );
    }


    protected Long getId(Product entity) {
        return entity.getId();
    }


    protected void setId(Product entity, Long id) {
        entity.setId(id);
    }
}
