// Spring giới hạn mỗi trang ở 100 bản ghi. Một số màn hình lọc phía client
// cần đầy đủ dữ liệu, nên lấy lần lượt tất cả các trang.
export async function fetchAllPages(fetchPage, params = {}) {
  const items = [];
  let page = 0;
  let result;
  do {
    result = await fetchPage({ ...params, page, size: 100 });
    items.push(...result.items);
    page += 1;
  } while (result.items.length > 0 && items.length < result.totalItems);
  return { ...result, items, page: 0, size: items.length };
}
