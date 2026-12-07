export default function PaginationBar({ page, totalPages, onPageChange }) {
  if (!totalPages || totalPages <= 1) return null;

  return (
    <div className="d-flex justify-content-between align-items-center mt-3">
      <small className="text-muted">
        Page {page + 1} of {totalPages}
      </small>
      <div className="btn-group">
        <button
          className="btn btn-sm btn-outline-secondary"
          disabled={page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          <i className="bi bi-chevron-left me-1" />
          Previous
        </button>
        <button
          className="btn btn-sm btn-outline-secondary"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next
          <i className="bi bi-chevron-right ms-1" />
        </button>
      </div>
    </div>
  );
}
