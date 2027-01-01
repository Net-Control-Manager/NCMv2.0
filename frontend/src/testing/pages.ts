/** One page of a list, as the API answers it. */
export function pageOf<Row>(content: Row[], number = 0, totalPages = 1) {
  return { content, page: { number, size: 20, totalElements: content.length, totalPages } };
}
