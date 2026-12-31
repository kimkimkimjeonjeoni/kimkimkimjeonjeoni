import { Link } from 'react-router-dom'
import { Photo, Price, Status } from './ui'

export const ProductCard = ({ product, brand }) => (
  <Link to={`/products/${product.id}`} className={`card ${product.soldOut ? 'soldout' : ''}`}>
    <Photo src={product.thumbnailUrl} name={product.name} />
    {brand && <strong className="small">{brand}</strong>}
    <Price value={product.price} />
    <span className="card-name">{product.name}</span>
    {product.soldOut ? <Status label="품절" /> : product.likeCount > 0 && <span className="small muted">좋아요 {product.likeCount}</span>}
  </Link>
)

export const ProductGrid = ({ products }) => (
  <div className="goods">{products.map((p) => <ProductCard key={p.id} product={p} />)}</div>
)
